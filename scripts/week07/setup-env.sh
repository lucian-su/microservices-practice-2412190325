#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"

# Preserve the existing Week 06 database credentials and generate them if absent.
bash scripts/week06/setup-env.sh

python3 - <<'PY'
from pathlib import Path
import secrets, base64, os

path = Path('.env')
lines = path.read_text().splitlines() if path.exists() else []
values = {}
for line in lines:
    stripped = line.strip()
    if stripped and not stripped.startswith('#') and '=' in stripped:
        key, value = stripped.split('=', 1)
        values[key.strip()] = value.strip()

defaults = {
    'NACOS_AUTH_TOKEN': base64.b64encode(secrets.token_bytes(32)).decode('ascii'),
    'NACOS_AUTH_IDENTITY_KEY': 'scyBoardgameServerIdentity',
    'NACOS_AUTH_IDENTITY_VALUE': secrets.token_hex(16),
    'NACOS_PASSWORD': ''.join(secrets.choice('ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789') for _ in range(20)),
    'NACOS_NAMESPACE': '',
    'NACOS_GROUP': 'BOARDGAME_GROUP',
    'NACOS_CONSOLE_PORT': '18080',
    'NACOS_HTTP_PORT': '8848',
    'NACOS_GRPC_PORT': '9848',
    'HTTP_CONNECT_TIMEOUT_MS': '2000',
    'HTTP_READ_TIMEOUT_MS': '3000',
    'MAVEN_USE_PROXY': 'false',
    'RABBITMQ_USER': 'boardgame',
    'RABBITMQ_PASSWORD': secrets.token_hex(20),
    'RABBITMQ_MANAGEMENT_PORT': '15672',
}
for key, default in defaults.items():
    current = values.get(key, '')
    if not current or current.startswith(('replace-', 'replace_')) or current == 'GENERATE_WITH_SETUP_SCRIPT':
        values[key] = default

# Retain unrelated existing entries and update/add only Week 07 keys.
keys = set(defaults)
output = []
written = set()
for line in lines:
    stripped = line.strip()
    if stripped and not stripped.startswith('#') and '=' in stripped:
        key = stripped.split('=', 1)[0].strip()
        if key in keys:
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
print('Week 07 Nacos credentials prepared in .env; secrets were not printed.')
print('Keep .env local. Initialize the Nacos console password with the NACOS_PASSWORD value from .env.')
PY
