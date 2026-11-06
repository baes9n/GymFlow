#!/usr/bin/env python3
"""Static checks; NOT a substitute for ng build or runtime tests."""
from pathlib import Path
import re
import tinycss2
root=Path(__file__).parent.parent/'src'
html=list(root.glob('app/pages/*.html'))
assert len(html) >= 19, len(html)
for file in html:
    text=file.read_text()
    assert not re.search(r'<button[^>]*\(click\)="(?:reload|load|loadLinks)\(\)"[^>]*>\s*(?:↻\s*)?Actualizar\s*</button>',text),file
    assert not re.search(r'>\s*Actualizar\s*</button>',text),file
shell=(root/'app/pages/shell.ts').read_text()
assert 'interval(15000)' in shell and "fromEvent(window, 'focus')" in shell
assert 'document.querySelector' in shell and 'modal-backdrop' in shell
assert '(activate)="activatePage($event)"' in (root/'app/pages/shell.html').read_text()
inter=(root/'app/core/auth.interceptor.ts').read_text()
assert 'live.notifyChanged()' in inter and "['POST', 'PUT', 'PATCH', 'DELETE']" in inter
dash=(root/'app/pages/dashboard.ts').read_text()
for name in ['adminAttendanceSummary','adminAttendance()','membershipSummary','adminCashSummary','adminPayments','terminals','users']:
    assert name in dash,name
assert 'this.ready.set(true)' in dash
markup=(root/'app/pages/dashboard.html').read_text()
for x in ['Efectivo recibido hoy','Membresías vigentes','Terminales QR activas','Cobros recientes','Clientes por membresía']:
    assert x in markup,x
css=tinycss2.parse_stylesheet((root/'styles.css').read_text(),skip_whitespace=True,skip_comments=True)
assert not [e for e in css if e.type=='error']
print('Etapa 16: verificaciones estáticas correctas')
print('Plantillas:',len(html),'| Conexiones del dashboard: 7 | Sync: 15 s')
print('ATENCIÓN: falta ejecutar npm run build con las dependencias reales')
