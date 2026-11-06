#!/usr/bin/env python3
"""Validacion HTTP del backend: sin librerias Python adicionales."""
import json
import os
import sys
from urllib.error import HTTPError, URLError
from urllib.request import urlopen

base = os.environ.get('GYMFLOW_API_URL', 'http://127.0.0.1:8081').rstrip('/')
checks = [
    ('/api/public/status', 'GymFlow API'),
    ('/actuator/health', 'UP'),
]
for ruta, expected in checks:
    try:
        with urlopen(base + ruta, timeout=8) as response:
            body = json.load(response)
            status = response.status
        if ruta.endswith('status'):
            valid = body.get('application') == expected and body.get('status') == 'running'
        else:
            valid = body.get('status') == expected
        print(('OK' if valid else 'ERROR'), ruta, '-> HTTP', status, body)
        if not valid:
            sys.exit(1)
    except (HTTPError, URLError, TimeoutError, ValueError) as exc:
        print('ERROR', ruta, '->', exc)
        sys.exit(1)
print('PRUEBAS ETAPA 01 COMPLETADAS')
