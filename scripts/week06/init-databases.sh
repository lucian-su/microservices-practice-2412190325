#!/usr/bin/env bash
set -euo pipefail
# Generated passwords are hexadecimal. Reject anything unsafe before SQL interpolation.
for key in MEMBER_DB_PASSWORD ACTIVITY_DB_PASSWORD REGISTRATION_DB_PASSWORD; do
  value="${!key}"
  [[ "$value" =~ ^[A-Za-z0-9_-]{16,128}$ ]] || { echo "Invalid database password format for $key"; exit 1; }
done
MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot <<SQL
CREATE DATABASE IF NOT EXISTS members_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs;
CREATE DATABASE IF NOT EXISTS activities_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs;
CREATE DATABASE IF NOT EXISTS registrations_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs;
CREATE USER IF NOT EXISTS 'member_app'@'%' IDENTIFIED BY '${MEMBER_DB_PASSWORD}';
CREATE USER IF NOT EXISTS 'activity_app'@'%' IDENTIFIED BY '${ACTIVITY_DB_PASSWORD}';
CREATE USER IF NOT EXISTS 'registration_app'@'%' IDENTIFIED BY '${REGISTRATION_DB_PASSWORD}';
GRANT ALL PRIVILEGES ON members_db.* TO 'member_app'@'%';
GRANT ALL PRIVILEGES ON activities_db.* TO 'activity_app'@'%';
GRANT ALL PRIVILEGES ON registrations_db.* TO 'registration_app'@'%';
SQL
