#!/usr/bin/env python3
"""Create a Spring Boot service module and register it in the shared build."""

import argparse
import re
from pathlib import Path


JAVA_KEYWORDS = set("""
    abstract assert boolean break byte case catch char class const continue default do double else enum extends
    final finally float for goto if implements import instanceof int interface long native new package private
    protected public return short static strictfp super switch synchronized this throw throws transient try void
    volatile while true false null
""".split())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("name", help="lowercase name used in the Java package, deployment and route")
    args = parser.parse_args()
    name = args.name
    if not re.fullmatch(r"[a-z]{2,30}", name) or name in JAVA_KEYWORDS or name in {
        "postgres", "template", "keycloak", "redis", "kafka", "clickhouse", "mailpit",
        "logstash", "elasticsearch", "kibana", "identity",
    }:
        parser.error("use an unused name of 2–30 lowercase ASCII letters")
    root = Path(__file__).resolve().parents[1]
    registry = root / "services.txt"
    registered = registry.read_text(encoding="utf-8").splitlines()
    module = root / name
    if module.exists() or name in registered:
        parser.error(f"{name} already exists")

    application = name.capitalize() + "Application"
    java = module / f"src/main/java/dev/riverbank/{name}"
    java.mkdir(parents=True)
    (java / f"{application}.java").write_text(
        f"""package dev.riverbank.{name};

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {{"dev.riverbank.common", "dev.riverbank.platform", "dev.riverbank.{name}"}})
public class {application} {{
    public static void main(String[] args) {{
        SpringApplication.run({application}.class, args);
    }}
}}
""",
        encoding="utf-8",
    )
    resources = module / "src/main/resources"
    resources.mkdir(parents=True)
    migrations = resources / "db/migration"
    migrations.mkdir(parents=True)
    (migrations / "V1__initial_schema.sql").write_text("-- Initial service schema.\n", encoding="utf-8")
    (resources / "application.properties").write_text(
        f"""spring.application.name={name}
spring.config.import=classpath:bank.properties
spring.datasource.url=${{DB_URL:jdbc:postgresql://postgres:5432/{name}}}
spring.datasource.username=${{DB_USER:{name}}}
spring.datasource.password=${{DB_PASSWORD}}
""",
        encoding="utf-8",
    )
    registry.write_text("\n".join([*registered, name]) + "\n", encoding="utf-8")
    print(f"Created {name}. See README.md under «Добавление сервиса» for deployment wiring.")


if __name__ == "__main__":
    main()
