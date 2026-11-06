#!/usr/bin/env python3
"""Chequeos de estructura del dashboard por membresía. No sustituye ng build."""
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
html = (ROOT / 'src/app/pages/dashboard.html').read_text()
shell = (ROOT / 'src/app/pages/shell.html').read_text()
routes = (ROOT / 'src/app/app.routes.ts').read_text()
logic = (ROOT / 'src/app/pages/dashboard.ts').read_text()
qr = (ROOT / 'src/app/shared/client-qr-card.ts').read_text()
for text in ['<gf-client-qr-card','memberIsActive','activeRoutines','foodPlan','todayMeals','gf-client-metrics']:
    assert text in html, f'Falta el módulo visual {text}'
assert 'routerLink="/sistema/mi-acceso"' not in shell, 'El QR sigue en el menú'
assert "path: 'mi-acceso', redirectTo: 'panel'" in routes, 'Falta redirección de enlaces antiguos'
assert 'const guided = level ===' in logic and 'const premium = level ===' in logic, 'No hay control de endpoints por nivel'
assert 'premium ? this.api.myFoodPlans()' in logic, 'Alimentación consultada sin validar Premium'
assert 'guided ? this.api.myRoutines()' in logic, 'Rutinas consultadas sin validar Plus/Premium'
assert 'document.addEventListener' in qr and 'document.removeEventListener' in qr, 'Falta limpieza del QR'
assert 'takeUntilDestroyed(this.destroyRef)' in qr
assert '*ngIf="isPremium" routerLink="/sistema/alimentacion"' in shell
print('Etapa 20: dashboard, permisos por plan, QR dinámico y navegación: OK')
