#!/usr/bin/env bash
set -euo pipefail
for key in W06_NOTIFICATION_DB_PASSWORD; do
  value="${!key:?Missing $key}"
  [[ "$value" =~ ^[A-Za-z0-9_-]{16,128}$ ]] || { echo "Invalid database password format for $key"; exit 1; }
done
: "${MYSQL_ROOT_PASSWORD:?Missing MYSQL_ROOT_PASSWORD}"
MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -h mysql -uroot <<SQL
CREATE DATABASE IF NOT EXISTS notifications_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs;
CREATE USER IF NOT EXISTS 'notification_app'@'%' IDENTIFIED BY '${W06_NOTIFICATION_DB_PASSWORD}';
ALTER USER 'notification_app'@'%' IDENTIFIED BY '${W06_NOTIFICATION_DB_PASSWORD}';
GRANT ALL PRIVILEGES ON notifications_db.* TO 'notification_app'@'%';
SQL
echo 'notification database and notification_app are ready.'
