#!/usr/bin/env python3
"""Checks source consistency; run `npm run build` for the actual Angular compilation."""
from pathlib import Path
import re
from sys import exit
base=Path(__file__).resolve().parents[1]
app=base/'src/app'
views=sorted((app/'pages').glob('*.html'))
errors=[]
for view in views:
    text=view.read_text()
    if 'Plataforma conectada' in text:
        errors.append(f'{view.name}: texto técnico redundante')
    if '<select' in text and view.name not in ('cash.html','profile.html','nutrition.html','plans.html'):
        errors.append(f'{view.name}: selector largo no deseado')
    if view.name == 'cash.html' and ('name="planId"' not in text or 'name="periodoMeses"' not in text):
        errors.append('cash.html: faltan las dos selecciones cortas de plan y duración')
    if re.search(r'<section\s+class="modal(?: |")',text):
        errors.append(f'{view.name}: diálogo sin gestión de foco')
    if 'gfModalFocus' in text and 'ModalFocus' not in view.with_suffix('.ts').read_text():
        errors.append(f'{view.name}: falta importar la directiva de foco')
model=(app/'core/models.ts').read_text()
if 'metodoPago:' not in model or 'cajeroId:' not in model:
    errors.append('models.ts: faltan campos de pago')
receipt=(app/'shared/receipt-document.html')
if not receipt.is_file() or 'FACTURADO A' not in receipt.read_text() or 'TOTAL PAGADO' not in receipt.read_text():
    errors.append('Falta el documento comercial de pago')
css=(base/'src/styles.css').read_text()
if '@media print' not in css or 'prefers-reduced-motion:reduce' not in css:
    errors.append('Faltan estilos de impresión o movimiento reducido')
print(f'Plantillas verificadas: {len(views)}')
print('Autocompletados presentes:',sum(v.read_text().count('gf-search-picker')//2 for v in views))
print('Errores de consistencia:',len(errors))
for error in errors: print(' -',error)
if errors: exit(1)
