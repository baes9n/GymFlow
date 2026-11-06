#!/usr/bin/env python3
"""Etapa 15: verificaciones estáticas. No sustituyen al compilador Angular."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
p=root/'src/app/pages'
plans=(p/'plans.html').read_text()
cash=(p/'cash.html').read_text()
attendance=(p/'attendance.html').read_text()
terminal=(p/'access-terminals.html').read_text()
dashboard=(p/'dashboard.html').read_text()
assert 'Planes anteriores' not in plans
assert 'tier-featured' not in plans
assert plans.count('detailsPlan.set(p)')>=1
assert '[(ngModel)]="planId"' in cash
assert cash.count('<select') == 2
assert 'showHistory=true' in cash and 'history-modal' in cash
assert 'Ingreso excepcional' in attendance and 'manualOpen=true' in attendance
assert 'Registrar ingreso</h2>' not in attendance
assert 'Acceso mediante QR' in attendance
assert 'showCreate=true' in terminal and 'role="dialog"' in terminal
assert 'Registrar una nueva entrada' not in dashboard
css=(root/'src/styles.css').read_text()
assert '.tier-grid-compact' in css and '.cash-layout-compact' in css and 'prefers-reduced-motion' in css
print('ETAPA 15 OK: membresías, caja, accesos, terminales, dashboard y estilos')
