#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
python3 - <<'ENV'
from pathlib import Path
import os,secrets
p=Path('.env')
old=p.read_text() if p.exists() else ''
keys={line.split('=',1)[0].strip() for line in old.splitlines() if '=' in line and not line.lstrip().startswith('#')}
extra=''
for key in ['W06_MYSQL_ROOT_PASSWORD','W06_MEMBER_DB_PASSWORD','W06_ACTIVITY_DB_PASSWORD','W06_REGISTRATION_DB_PASSWORD']:
    if key not in keys:extra+=key+'='+secrets.token_hex(20)+'\n'
if extra:p.write_text(old.rstrip('\n')+'\n'+extra)
os.chmod(p,0o600)
print('Week06 credentials ready; existing Week05 credentials preserved. Passwords not printed.')
ENV
