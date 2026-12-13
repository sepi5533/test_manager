#!/bin/bash
# Creates the application schema user in FREEPDB1 (idempotent).
# Runs inside the Oracle container as the oracle OS user:
#   - automatically on first DB creation (docker-compose mounts this folder to /opt/oracle/scripts/setup)
#   - or manually via scripts/db-create-user.sh for an already-running container
set -euo pipefail

: "${APP_USER:?APP_USER is required}"
: "${APP_USER_PASSWORD:?APP_USER_PASSWORD is required}"
PDB_NAME="${PDB_NAME:-FREEPDB1}"

sqlplus -s / as sysdba <<SQL
WHENEVER SQLERROR EXIT SQL.SQLCODE
SET FEEDBACK OFF
ALTER SESSION SET CONTAINER = ${PDB_NAME};

DECLARE
  n NUMBER;
BEGIN
  SELECT COUNT(*) INTO n FROM dba_users WHERE username = UPPER('${APP_USER}');
  IF n = 0 THEN
    EXECUTE IMMEDIATE 'CREATE USER ${APP_USER} IDENTIFIED BY "${APP_USER_PASSWORD}" '
                   || 'DEFAULT TABLESPACE USERS TEMPORARY TABLESPACE TEMP QUOTA UNLIMITED ON USERS';
    DBMS_OUTPUT.PUT_LINE('created');
  ELSE
    EXECUTE IMMEDIATE 'ALTER USER ${APP_USER} IDENTIFIED BY "${APP_USER_PASSWORD}" ACCOUNT UNLOCK';
  END IF;
END;
/

GRANT CREATE SESSION, CREATE TABLE, CREATE VIEW, CREATE SEQUENCE,
      CREATE PROCEDURE, CREATE TRIGGER, CREATE SYNONYM, CREATE TYPE TO ${APP_USER};
-- Dedicated profile so the dev schema password does not expire (DEFAULT profile untouched)
DECLARE
  n NUMBER;
BEGIN
  SELECT COUNT(*) INTO n FROM dba_profiles WHERE profile = 'TM_APP_PROFILE' AND ROWNUM = 1;
  IF n = 0 THEN
    EXECUTE IMMEDIATE 'CREATE PROFILE TM_APP_PROFILE LIMIT PASSWORD_LIFE_TIME UNLIMITED';
  END IF;
END;
/
ALTER USER ${APP_USER} PROFILE TM_APP_PROFILE;
SQL

echo "App user ${APP_USER} is ready in ${PDB_NAME}."
