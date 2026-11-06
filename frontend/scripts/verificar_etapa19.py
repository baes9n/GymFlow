#!/usr/bin/env python3
"""Chequeo estático de la etapa 19. No sustituye ng build ni pruebas reales."""
from pathlib import Path
base=Path(__file__).resolve().parents[1]
root=base.parent
checks={
 'registro sin facturacion': 'numeroDocumento' not in (base/'src/app/pages/register.html').read_text(),
 'registro incluye fecha': 'fechaNacimiento' in (base/'src/app/pages/register.html').read_text(),
 'modelo usuario fecha': 'fechaNacimiento' in (base/'src/app/core/models.ts').read_text(),
 'checkout facturacion in situ': 'billingStep' in (base/'src/app/pages/plans.html').read_text() and 'saveBilling()' in (base/'src/app/pages/plans.html').read_text(),
 'caja puede completar datos': 'cash-doc-type' in (base/'src/app/pages/cash.html').read_text(),
 'frontend perfil fecha': 'pro-dob' in (base/'src/app/pages/profile.html').read_text(),
 'migracion fecha': (root/'backend/src/main/resources/db/migration/V12__fecha_nacimiento_usuario.sql').is_file(),
 'backend registro con fecha': '@NotNull @Past LocalDate fechaNacimiento' in (root/'backend/src/main/java/com/gymflow/api/dto/RegistroClienteRequest.java').read_text(),
 'backend cobro verifica datos': 'Completa los datos de facturación antes de realizar el pago' in (root/'backend/src/main/java/com/gymflow/api/service/PagoService.java').read_text(),
}
for name,ok in checks.items():print(('OK  ' if ok else 'FAIL')+' '+name)
if not all(checks.values()):raise SystemExit(1)
