#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
python3 - <<'PY'
from pathlib import Path
import base64, os, secrets

path = Path('.env')
lines = path.read_text().splitlines() if path.exists() else []
values = {}
for line in lines:
    item = line.strip()
    if item and not item.startswith('#') and '=' in item:
        key, value = item.split('=', 1)
        values[key.strip()] = value.strip()

defaults = {
    'MYSQL_ROOT_PASSWORD': ''.join(secrets.choice('ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789') for _ in range(32)),
    'NACOS_AUTH_TOKEN': base64.b64encode(secrets.token_bytes(32)).decode('ascii'),
    'NACOS_AUTH_IDENTITY_KEY': 'courseServerIdentity',
    'NACOS_AUTH_IDENTITY_VALUE': secrets.token_hex(16),
    'NACOS_PASSWORD': ''.join(secrets.choice('ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789') for _ in range(20)),
    'NACOS_NAMESPACE': '',
    'NACOS_GROUP': 'COURSE_GROUP',
    'NACOS_CONSOLE_PORT': '18080',
    'NACOS_HTTP_PORT': '8848',
    'NACOS_GRPC_PORT': '9848',
    'USER_DB_PASSWORD': secrets.token_hex(20),
    'USER_PORT': '8081',
    'CATALOG_DB_PASSWORD': secrets.token_hex(20),
    'CATALOG_PORT': '8082',
    'ENROLLMENT_DB_PASSWORD': secrets.token_hex(20),
    'ENROLLMENT_PORT': '8083',
    'MAVEN_USE_PROXY': 'false',
}
for key, default in defaults.items():
    current = values.get(key, '')
    if not current or current.startswith('change-') or current == 'GENERATE_WITH_SETUP_SCRIPT':
        values[key] = default

output, written = [], set()
for line in lines:
    item = line.strip()
    if item and not item.startswith('#') and '=' in item:
        key = item.split('=', 1)[0].strip()
        if key in defaults:
            if key not in written:
                output.append(f'{key}={values[key]}')
                written.add(key)
            continue
    output.append(line)
for key in defaults:
    if key not in written:
        output.append(f'{key}={values[key]}')

path.write_text('\n'.join(output).rstrip() + '\n')
os.chmod(path, 0o600)
print('Course .env credentials prepared; secrets were not printed.')
print('Use NACOS_PASSWORD from .env when initializing the Nacos console account.')
PY
