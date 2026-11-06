"""Verificaciones de estructura sin dependencias de Python de terceros.
No sustituye ng build ni pruebas de integración.
"""
import json
from html.parser import HTMLParser
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PAGES = ROOT / 'src/app/pages'

class Tags(HTMLParser):
    void = {'br','hr','img','input','meta','link','source','area','base','col','embed','param','track','wbr'}
    def __init__(self):
        super().__init__()
        self.stack = []
        self.errors = []
    def handle_starttag(self, tag, attrs):
        if tag not in self.void:
            self.stack.append(tag)
    def handle_startendtag(self, tag, attrs):
        pass
    def handle_endtag(self, tag):
        if tag not in self.void:
            if not self.stack or self.stack[-1] != tag:
                self.errors.append(f'Cierre no esperado: {tag}')
            else:
                self.stack.pop()

json.loads((ROOT / 'package.json').read_text())
json.loads((ROOT / 'angular.json').read_text())
json.loads((ROOT / 'proxy.conf.json').read_text())
required = ['landing','login','register','shell','dashboard','plans','users','links','students','attendance','sport','progress']
for name in required:
    src = PAGES / f'{name}.ts'
    template = PAGES / f'{name}.html'
    assert src.exists() and template.exists(), f'Archivo faltante: {name}'
    h = Tags()
    h.feed(template.read_text())
    assert not h.errors and not h.stack, f'HTML inválido en {template.name}: {h.errors}, {h.stack}'
assert 'localhost' in json.loads((ROOT / 'package.json').read_text())['scripts']['start']
assert (ROOT / 'src/styles.css').exists()
assert not any(p.is_file() and p.name.startswith('.env.local') for p in ROOT.rglob('*'))
print('OK: estructura, JSON, 12 componentes, HTML y proxy. Falta ng build.')
