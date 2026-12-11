#!/usr/bin/env python3
"""Exercise the local Compose stack via Keycloak PKCE and the public API."""
import argparse
import base64
import hashlib
import http.cookiejar
import json
import os
import secrets
import time
import uuid
from html.parser import HTMLParser
from urllib import parse, request
from urllib.error import HTTPError

REALM = "http://localhost:8180/realms/river/protocol/openid-connect"
API = "http://localhost:8080"
MAILPIT = os.environ.get("MAILPIT", "http://localhost:8025")
REDIRECT = API + "/"
CLIENT_ID = os.environ.get("RIVER_OIDC_CLIENT", "river-cli")


class AuthorizationCode(Exception):
    def __init__(self, location):
        self.location = location


class CaptureCallback(request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        if parse.urlsplit(newurl)._replace(query="", fragment="").geturl() == REDIRECT:
            fp.close()
            raise AuthorizationCode(newurl)
        return super().redirect_request(req, fp, code, msg, headers, newurl)


class LoginForm(HTMLParser):
    action = None

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == "form" and attrs.get("id") == "kc-form-login":
            self.action = attrs["action"]


class LocalKeycloakCookiePolicy(http.cookiejar.DefaultCookiePolicy):
    def return_ok_secure(self, cookie, req):
        # Match browser behavior for the local Keycloak demo over HTTP.
        return (req.host == parse.urlsplit(REALM).netloc
                or super().return_ok_secure(cookie, req))


def token(username):
    verifier = secrets.token_urlsafe(48)
    digest = hashlib.sha256(verifier.encode()).digest()
    challenge = base64.urlsafe_b64encode(digest).rstrip(b"=").decode()
    state = secrets.token_urlsafe(24)
    cookies = http.cookiejar.CookieJar(policy=LocalKeycloakCookiePolicy())
    client = request.build_opener(CaptureCallback(), request.HTTPCookieProcessor(cookies))
    params = dict(client_id=CLIENT_ID, redirect_uri=REDIRECT, response_type="code",
                  scope="openid", code_challenge_method="S256", code_challenge=challenge, state=state)
    page = client.open(REALM + "/auth?" + parse.urlencode(params), timeout=15)
    form = LoginForm()
    form.feed(page.read().decode())
    if not form.action or parse.urlsplit(form.action).netloc != "localhost:8180":
        raise RuntimeError("Unexpected local Keycloak login form")
    credentials = parse.urlencode(dict(username=username, password="River-demo-123")).encode()
    try:
        with client.open(form.action, credentials, timeout=15):
            raise RuntimeError("Login form did not return an authorization code for " + username)
    except AuthorizationCode as callback:
        values = parse.parse_qs(parse.urlsplit(callback.location).query)
    if values.get("state") != [state] or "code" not in values:
        raise RuntimeError("Keycloak login failed for " + username)
    body = dict(code=values["code"][0], redirectUri=REDIRECT, codeVerifier=verifier)
    return api(None, "auth/login", "POST", body)["accessToken"]


def api(bearer, path, method="GET", body=None, key=None):
    headers = {} if bearer is None else {"Authorization": "Bearer " + bearer}
    if key:
        headers["Idempotency-Key"] = key
    data = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode()
    req = request.Request(API + "/api/" + path, data=data, headers=headers, method=method)
    with request.urlopen(req, timeout=15) as response:
        raw = response.read()
        return json.loads(raw) if raw else None


def mailpit_messages():
    with request.urlopen(MAILPIT + "/api/v1/messages?limit=50", timeout=5) as response:
        return json.load(response).get("messages", [])


def wait_for_email(recipient, known_ids):
    deadline = time.time() + 20
    while time.time() < deadline:
        for message in mailpit_messages():
            if message["ID"] in known_ids:
                continue
            addresses = [item.get("Address", "") if isinstance(item, dict) else str(item)
                         for item in message.get("To", [])]
            if recipient.lower() in (address.lower() for address in addresses):
                return message
        time.sleep(0.5)
    raise RuntimeError("No password reset email for " + recipient)


def auth_smoke():
    username = "smoke-" + uuid.uuid4().hex[:10]
    email = username + "@example.test"
    api(None, "auth/register", "POST", dict(username=username, email=email,
                                           password="River-demo-123", firstName="Смоук", lastName="Тест"))
    assert api(token(username), "accounts") == []
    known_ids = {message["ID"] for message in mailpit_messages()}
    api(None, "auth/password-reset", "POST", dict(usernameOrEmail=username))
    message = wait_for_email(email, known_ids)
    print("OK · регистрация и письмо сброса · " + message["Subject"])


def account(bearer):
    rows = api(bearer, "accounts")
    if not rows:
        api(bearer, "accounts", "POST", key=str(uuid.uuid4()))
        rows = api(bearer, "accounts")
    return max(rows, key=lambda a: a["available"])


def check_customer_access(bearer, source, target):
    key = str(uuid.uuid4())
    for path, method, body in [
        ("accounts", "GET", None),
        ("accounts", "POST", None),
        ("accounts/" + source["id"] + "/entries", "GET", None),
        ("payments", "GET", None),
        ("payments", "POST", dict(source=source["id"], target=target["id"], amount=1)),
    ]:
        try:
            api(bearer, path, method, body, key)
        except HTTPError as error:
            if error.code == 403:
                continue
            raise
        raise RuntimeError(f"Expected HTTP 403 for {method} /api/{path}")


def smoke():
    sender, recipient = token("anna"), token("boris")
    source, target = account(sender), account(recipient)
    if source["available"] < 1:
        raise RuntimeError("Anna needs at least one test ruble")
    key = str(uuid.uuid4())
    body = dict(source=source["id"], target=target["id"], amount=1)
    operation = api(sender, "payments", "POST", body, key)
    assert api(sender, "payments", "POST", body, key) == operation
    for _ in range(90):
        rows = api(sender, "payments")
        payment = next(p for p in rows if p["id"] == operation)
        if payment["status"] != "PROCESSING":
            assert payment["status"] == "COMPLETED", payment["status"]
            break
        time.sleep(1)
    else:
        raise RuntimeError("No final payment result in 90 seconds")
    for bearer, item, expected in [(sender, source, -1), (recipient, target, 1)]:
        entries = api(bearer, "accounts/" + item["id"] + "/entries")
        assert [e["delta"] for e in entries if e["operation"] == operation] == [expected]
    assert api(recipient, "accounts/" + source["id"] + "/entries") == []
    assert all(p["id"] != operation for p in api(recipient, "payments"))
    for username in ("admin", "analyst"):
        check_customer_access(token(username), source, target)
    print("OK · Keycloak, перевод, повтор HTTP-запроса, две проводки · " + operation)
    auth_smoke()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--token", choices=("anna", "boris", "analyst", "admin"),
                        help="Print a demo access token for curl")
    args = parser.parse_args()
    try:
        if args.token:
            print(token(args.token))
        else:
            smoke()
    except HTTPError as error:
        raise SystemExit("HTTP %s at %s" % (error.code, parse.urlsplit(error.url).path)) from error
