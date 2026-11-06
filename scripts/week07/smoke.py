#!/usr/bin/env python3
from pathlib import Path
import json
import os
import sys
import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parents[2]

def env_file():
    values = {}
    path = ROOT / '.env'
    if path.exists():
        for line in path.read_text().splitlines():
            line = line.strip()
            if line and not line.startswith('#') and '=' in line:
                key, value = line.split('=', 1)
                values[key.strip()] = value.strip()
    return values

ENV = env_file()

def value(key, default):
    return os.environ.get(key) or ENV.get(key) or default

def check(url, expected_up=False):
    print(f'GET {url}')
    request = urllib.request.Request(url, headers={'Accept': 'application/json'})
    try:
        with urllib.request.urlopen(request, timeout=10) as response:
            body = response.read().decode('utf-8', errors='replace')
            print(f'HTTP {response.status}')
            if body and 'actuator/health' in url:
                print(body)
                data = json.loads(body)
                if expected_up and data.get('status') != 'UP':
                    raise RuntimeError(f'Health is not UP: {url}')
            return
    except urllib.error.HTTPError as exc:
        body = exc.read().decode('utf-8', errors='replace')
        print(f'HTTP {exc.code}: {body}')
        raise RuntimeError(f'HTTP check failed: {url}') from exc
    except Exception as exc:
        raise RuntimeError(f'Check failed: {url}: {exc}') from exc

def main():
    nacos_console = f"http://127.0.0.1:{value('NACOS_CONSOLE_PORT', '18080')}/"
    check(nacos_console)
    for service, port in [('member-service', 8091), ('activity-service', 8092), ('registration-service', 8093)]:
        check(f'http://127.0.0.1:{port}/actuator/health', expected_up=True)
    print('SMOKE TEST PASSED: Nacos console and all three Actuator health endpoints are reachable.')

if __name__ == '__main__':
    try:
        main()
    except Exception as exc:
        print(f'SMOKE TEST FAILED: {exc}', file=sys.stderr)
        sys.exit(1)
