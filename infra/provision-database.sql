\set ON_ERROR_STOP on
\set service_password ''
\getenv service_password SERVICE_DB_PASSWORD

SELECT set_config('riverbank.service', :'service', false),
       set_config('riverbank.password_present', (length(:'service_password') > 0)::text, false);

DO $$
DECLARE
    service text := current_setting('riverbank.service');
BEGIN
    IF service !~ '^[a-z][a-z0-9_]{0,62}$'
       OR service IN ('postgres', 'template0', 'template1')
       OR service LIKE 'pg\_%' THEN
        RAISE EXCEPTION 'Invalid service name: %', service;
    END IF;
    IF NOT current_setting('riverbank.password_present')::boolean THEN
        RAISE EXCEPTION 'Set SERVICE_DB_PASSWORD before provisioning a database';
    END IF;
END
$$;

-- Serialize re-runs of this script without wrapping CREATE DATABASE in a transaction.
SELECT pg_advisory_lock(hashtextextended('riverbank/provision/' || :'service', 0));

DO $$
DECLARE
    service text := current_setting('riverbank.service');
BEGIN
    IF EXISTS (SELECT FROM pg_roles WHERE rolname = service
               AND (rolsuper OR rolcreaterole OR rolcreatedb OR rolreplication OR rolbypassrls OR NOT rolcanlogin)) THEN
        RAISE EXCEPTION 'Existing role % is unsuitable for a service', service;
    END IF;
    IF EXISTS (SELECT FROM pg_database WHERE datname = service AND pg_get_userbyid(datdba) <> service) THEN
        RAISE EXCEPTION 'Existing database % is owned by a different role', service;
    END IF;
END
$$;

-- Keep credentials, role flags, and ownership intact on a re-run.
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'service', :'service_password')
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = :'service')
\gexec

SELECT format('CREATE DATABASE %I OWNER %I', :'service', :'service')
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = :'service')
\gexec

REVOKE CONNECT ON DATABASE :"service" FROM PUBLIC;
GRANT CONNECT ON DATABASE :"service" TO :"service";

SELECT pg_advisory_unlock(hashtextextended('riverbank/provision/' || :'service', 0));
