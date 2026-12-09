SELECT current_setting('max_connections')::integer AS max_connections,
       current_setting('superuser_reserved_connections')::integer
           + current_setting('reserved_connections')::integer AS reserved_connections,
       count(*) AS client_connections
FROM pg_stat_activity
WHERE backend_type = 'client backend';

SELECT usename, datname, count(*) AS connections,
       count(*) FILTER (WHERE state = 'active') AS active
FROM pg_stat_activity
WHERE backend_type = 'client backend'
GROUP BY usename, datname
ORDER BY connections DESC, usename, datname;
