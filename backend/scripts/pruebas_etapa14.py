#!/usr/bin/env python3
"""Pruebas no destructivas del catálogo y las cotizaciones de GymFlow.
   Uso: python3 backend/scripts/pruebas_etapa14.py [http://localhost:8081]
   No crea usuarios ni procesa dinero.
"""
import json
import sys
import urllib.error
import urllib.request
from decimal import Decimal, ROUND_HALF_UP

BASE=(sys.argv[1] if len(sys.argv)>1 else 'http://localhost:8081').rstrip('/')

def get(path):
    try:
        with urllib.request.urlopen(BASE + path, timeout=12) as response:
            return response.status, json.load(response)
    except urllib.error.HTTPError as err:
        return err.code, err.read().decode('utf8',errors='replace')

status, rows=get('/api/public/planes/niveles')
assert status==200, f'No se pudo cargar el catálogo: HTTP {status}, {rows}'
tiers={p['nivel']:p for p in rows}
assert set(tiers)=={'BASIC','PLUS','PREMIUM'}, f'Se esperaban tres niveles, no {set(tiers)}'
print('OK: catálogo publicado con tres niveles.')
for level, plan in tiers.items():
    for months,discount in [(1,0),(3,5),(12,15)]:
        status,quote=get(f"/api/public/planes/{plan['id']}/cotizacion?meses={months}")
        assert status==200, f'{level} {months} meses HTTP {status}'
        base=Decimal(str(plan['precioUsd']))
        expected=(base*months*(Decimal(100-discount)/100)).quantize(Decimal('.01'),rounding=ROUND_HALF_UP)
        assert Decimal(str(quote['totalUsd']))==expected,(level,months,quote)
        assert quote['dias']==months*30,(level,months,quote)
        print(f'OK: {level:7s} {months:2d} mes(es) → USD {expected}')
    status,_=get(f"/api/public/planes/{plan['id']}/cotizacion?meses=2")
    assert status==400, f'Una duración inválida no fue rechazada: HTTP {status}'
print('OK: 1, 3 y 12 meses, descuentos y validación de duración.')
print('NOTA: faltan pruebas autenticadas de caja, cambios de nivel y servicios Premium.')
