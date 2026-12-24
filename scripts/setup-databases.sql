\set ON_ERROR_STOP on
SELECT NOT EXISTS (SELECT FROM pg_roles WHERE rolname='warranty') AS new_role \gset
\if :new_role
  BEGIN;
  CREATE ROLE warranty LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
  \echo Set a new password for the local warranty account. Enter it twice.
  \password warranty
  COMMIT;
\endif

WITH required(name) AS (
  VALUES ('customer_db'), ('warranty_db'), ('claims_db'), ('repair_db'), ('notification_db'), ('document_db')
)
SELECT format('CREATE DATABASE %I OWNER warranty', name)
FROM required WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname=name)
\gexec

SELECT datname,pg_get_userbyid(datdba) AS owner FROM pg_database
WHERE datname IN ('customer_db','warranty_db','claims_db','repair_db','notification_db','document_db')
ORDER BY datname;
