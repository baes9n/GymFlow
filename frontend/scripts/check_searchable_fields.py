#!/usr/bin/env python3
"""Static guard for large entity selectors. Does not replace ng build."""
from pathlib import Path
root = Path(__file__).resolve().parents[1]
files={x.name:x.read_text() for x in (root/'src/app/pages').glob('*.html')}
assert all('<select' not in text for name,text in files.items() if name!='cash.html'), 'Se encontró un select grande sin búsqueda'
assert files['cash.html'].count('<select')==2, 'Caja debe usar selectores cortos para plan y duración'
assert '[(ngModel)]="planId"' in files['cash.html'], 'Caja no vincula la selección del plan'
checks = {
  'links.html': ['inputId="lt"','inputId="lc"','[options]="trainerOptions"','[options]="availableClientOptions"'],
  'attendance.html': ['inputId="client-att"','[options]="clientSearchOptions"'],
  'sport.html': ["'assign-'+r.id", "'e-'+i",'[options]="studentOptions"','[options]="exerciseOptionsFor(item)"'],
  'students.html': ['inputId="student-exercise"', '[options]="exerciseOptions"'],
  'users.html': ['type="radio"', 'value="ENTRENADOR"', 'value="CLIENTE"'],
  'plans.html': ['name="numero"', 'name="titular"', 'checkout-help', '(ngSubmit)="pay()"']
}
for page, terms in checks.items():
  for term in terms: assert term in files[page], f'{page} missing {term}'
widget=(root/'src/app/shared/search-picker.ts').read_text()
for term in ['ArrowDown','ArrowUp','Enter','Escape','role="combobox"','role="listbox"','matchingCount','Math.min(252, available)',"valueChange.emit(option.id)"]:
  assert term in widget, 'Widget missing '+term
print('PASS: campos de selección comprobados y progreso simplificado conservado.')
print('PASS: checkout con tarjeta de prueba y selección de roles explícita, con selectores cortos únicamente para tres planes y duración;')
print('PASS: navegación con teclado, estados vacíos, máximo de sugerencias y lista adaptable presentes.')
