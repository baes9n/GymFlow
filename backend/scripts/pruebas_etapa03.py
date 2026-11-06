#!/usr/bin/env python3
"""GymFlow Etapa 03: pruebas API, permisos, planes y consulta de membresias.
No imprime contrasenas ni JWT. Requiere el backend ejecutandose en :8081.
"""
import getpass
import json
import secrets
import sys
import urllib.error
import urllib.parse
import urllib.request

BASE = 'http://127.0.0.1:8081'


def req(method, path, payload=None, token=None):
    headers = {'Accept': 'application/json'}
    data = None
    if payload is not None:
        headers['Content-Type'] = 'application/json'
        data = json.dumps(payload).encode('utf-8')
    if token:
        headers['Authorization'] = 'Bearer ' + token
    request = urllib.request.Request(BASE + path, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=15) as res:
            content = res.read().decode('utf-8')
            return res.status, json.loads(content) if content else {}
    except urllib.error.HTTPError as e:
        content = e.read().decode('utf-8')
        try:
            body = json.loads(content) if content else {}
        except ValueError:
            body = {'error': content[:200]}
        return e.code, body


def check(label, status, expected, body=None):
    success = status == expected
    print(('OK  ' if success else 'ERROR  ') + f'{label}: HTTP {status} (esperado {expected})')
    if not success:
        raise AssertionError(f'{label}: {str(body)[:250]}')


def confirm(label, condition):
    print(('OK  ' if condition else 'ERROR  ') + label)
    if not condition:
        raise AssertionError(label)


def main():
    email = input('Correo ADMIN [admin@gymflow.local]: ').strip() or 'admin@gymflow.local'
    password = getpass.getpass('Contrasena ADMIN: ')
    status, login = req('POST', '/api/auth/login', {'correo': email, 'password': password})
    check('Login ADMIN', status, 200, login)
    admin_token = login['accessToken']

    salt = secrets.token_hex(5)
    basics = {'nombre': 'Basico-' + salt, 'descripcion': 'Acceso regular al gimnasio',
              'precioUsd': 20.0, 'duracionDias': 30}
    premium = {'nombre': 'Premium-' + salt, 'descripcion': 'Gimnasio y entrenamiento',
               'precioUsd': 45.0, 'duracionDias': 30}
    status, a = req('POST', '/api/admin/planes', basics, admin_token)
    check('Crear plan Basico', status, 201, a)
    id_a = a['id']
    confirm('Precio conservado', float(a['precioUsd']) == 20 and a['activo'])

    status, b = req('POST', '/api/admin/planes', premium, admin_token)
    check('Crear plan Premium', status, 201, b)
    id_b = b['id']

    status, _ = req('POST', '/api/admin/planes', {**basics, 'nombre': basics['nombre'].upper()}, admin_token)
    check('No duplicar nombre ignorando mayusculas', status, 409)

    status, body = req('GET', f'/api/public/planes/{id_a}')
    check('Detalle publico de plan activo', status, 200, body)
    confirm('Nombre del plan correcto', body['nombre'] == basics['nombre'])

    q = urllib.parse.quote(salt)
    status, data = req('GET', f'/api/public/planes?buscar={q}&pagina=0&tamano=10')
    check('Catalogo publico y busqueda', status, 200, data)
    confirm('Dos planes activos visibles', len(data['content']) == 2)

    status, _ = req('GET', '/api/public/planes?pagina=-1')
    check('Paginacion negativa bloqueada', status, 400)
    status, _ = req('GET', '/api/admin/planes?tamano=999', token=admin_token)
    check('Tamano de pagina invalido bloqueado', status, 400)

    status, _ = req('POST', '/api/admin/planes', {**premium, 'nombre': 'Invalido-' + salt, 'precioUsd': -2}, admin_token)
    check('Precio negativo bloqueado', status, 400)
    status, _ = req('POST', '/api/admin/planes', {**premium, 'nombre': 'MuyLargo-' + salt, 'duracionDias': 0}, admin_token)
    check('Duracion invalida bloqueada', status, 400)

    updated = {**basics, 'descripcion': 'Acceso actualizado al gimnasio', 'precioUsd': 22.50}
    status, body = req('PUT', f'/api/admin/planes/{id_a}', updated, admin_token)
    check('Actualizar plan', status, 200, body)
    confirm('Nuevo precio del plan', float(body['precioUsd']) == 22.5)

    status, _ = req('PUT', f'/api/admin/planes/{id_a}', {**updated, 'nombre': premium['nombre']}, admin_token)
    check('Nombre duplicado en actualizacion bloqueado', status, 409)

    status, _ = req('GET', '/api/admin/planes')
    check('Listado de administracion requiere JWT', status, 401)

    client_email = f'cliente.planes.{salt}@gymflow.local'
    client_password = secrets.token_urlsafe(20)
    status, client = req('POST', '/api/auth/registro', {
        'nombre': 'Cliente', 'apellido': 'Planes',
        'correo': client_email, 'password': client_password})
    check('Registrar cliente', status, 201, client)
    status, cl = req('POST', '/api/auth/login', {'correo': client_email, 'password': client_password})
    check('Login CLIENTE', status, 200, cl)
    client_token = cl['accessToken']

    status, _ = req('GET', '/api/admin/planes', token=client_token)
    check('Cliente no ve administracion', status, 403)
    status, _ = req('POST', '/api/admin/planes', {
        'nombre': 'NoAutorizado-' + salt, 'precioUsd': 1.0, 'duracionDias': 30}, client_token)
    check('Cliente no puede crear plan', status, 403)

    status, mine = req('GET', '/api/cliente/membresia', token=client_token)
    check('Cliente consulta membresia', status, 200, mine)
    confirm('Sin compra, cliente sin membresia', mine['tieneMembresia'] is False and mine['membresia'] is None)
    status, _ = req('GET', '/api/cliente/membresia')
    check('Membresia personal requiere JWT', status, 401)
    status, _ = req('GET', '/api/cliente/membresia', token=admin_token)
    check('Solo rol CLIENTE consulta membresia propia', status, 403)

    status, adm = req('GET', f'/api/admin/membresias?clienteId={client["id"]}', token=admin_token)
    check('Administrador lista membresias de cliente', status, 200, adm)
    confirm('Aun no existe membresia porque no hay pago', adm['totalElements'] == 0)

    # Los planes se conservan para auditoria, pero no quedan publicados tras la prueba.
    for ident in (id_a, id_b):
        status, body = req('PATCH', f'/api/admin/planes/{ident}/estado', {'activo': False}, admin_token)
        check('Desactivar plan', status, 200, body)
    status, _ = req('GET', f'/api/public/planes/{id_a}')
    check('Plan inactivo oculto al publico', status, 404)
    status, data = req('GET', f'/api/public/planes?buscar={q}')
    check('Catalogo oculta planes inactivos', status, 200, data)
    confirm('Ya no aparecen planes de prueba', len(data['content']) == 0)
    status, body = req('GET', f'/api/admin/planes/{id_a}', token=admin_token)
    check('Administrador conserva acceso a plan inactivo', status, 200, body)
    status, body = req('PATCH', f'/api/admin/planes/{id_a}/estado', {'activo': True}, admin_token)
    check('Reactivar plan', status, 200, body)
    status, body = req('GET', f'/api/public/planes/{id_a}')
    check('Plan reactivado vuelve al catalogo', status, 200, body)
    status, _ = req('PATCH', f'/api/admin/planes/{id_a}/estado', {'activo': False}, admin_token)
    check('Desactivar al finalizar prueba', status, 200)

    print('\nPRUEBAS ETAPA 03 COMPLETADAS')
    print('Planes desactivados y cliente conservados como evidencia en PostgreSQL.')
    print('No se activaron membresias: requieren pago simulado en la siguiente etapa.')

if __name__ == '__main__':
    try:
        main()
    except (OSError, ValueError, KeyError, AssertionError) as exc:
        print('Error de prueba:', exc)
        sys.exit(1)
