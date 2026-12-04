#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
python3 - <<'ENV'
from pathlib import Path
import os, secrets

p = Path('.env')
lines = p.read_text().splitlines() if p.exists() else []
values = {}
for line in lines:
    item = line.strip()
    if item and not item.startswith('#') and '=' in item:
        key, value = item.split('=', 1)
        values[key.strip()] = value.strip()

keys = [
    'W06_MYSQL_ROOT_PASSWORD',
    'W06_MEMBER_DB_PASSWORD',
    'W06_ACTIVITY_DB_PASSWORD',
    'W06_REGISTRATION_DB_PASSWORD',
    'W06_NOTIFICATION_DB_PASSWORD',
]
for key in keys:
    if not values.get(key) or values[key].startswith('replace_'):
        values[key] = secrets.token_hex(20)

output = []
written = set()
for line in lines:
    item = line.strip()
    if item and not item.startswith('#') and '=' in item:
        key = item.split('=', 1)[0].strip()
        if key in keys:
            if key not in written:
                output.append(f'{key}={values[key]}')
                written.add(key)
            continue
    output.append(line)
for key in keys:
    if key not in written:
        output.append(f'{key}={values[key]}')

p.write_text('\n'.join(output).rstrip() + '\n')
os.chmod(p, 0o600)
print('Week06 database credentials ready; existing Week05 credentials preserved. Passwords not printed.')
ENV
