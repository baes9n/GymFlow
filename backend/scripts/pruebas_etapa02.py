#!/usr/bin/env python3
"""Pruebas de integracion de GymFlow Etapa 02, solo urllib (stdlib).
Crea registros de demostracion; no imprime passwords ni JWT.
"""
import getpass
import json
import secrets
import sys
import urllib.error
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
    r = urllib.request.Request(BASE + path, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(r, timeout=12) as res:
            content = res.read().decode('utf-8')
            return res.status, json.loads(content) if content else {}
    except urllib.error.HTTPError as e:
        content = e.read().decode('utf-8')
        try:
            body = json.loads(content)
        except (ValueError, TypeError):
            body = {'error': content[:250]}
        return e.code, body

def verificar(label, actual, esperado):
    correcto = actual == esperado
    print(f'{"OK " if correcto else "FALLO"} {label} (HTTP {actual}, esperado {esperado})')
    if not correcto:
        raise AssertionError(f'{label}: {actual} != {esperado}')

def main():
    admin_email = input('Correo ADMIN [admin@gymflow.local]: ').strip() or 'admin@gymflow.local'
    admin_pw = getpass.getpass('Contrasena ADMIN: ')
    st, admin = req('POST', '/api/auth/login', {'correo': admin_email, 'password': admin_pw})
    verificar('Login ADMIN', st, 200)
    a = admin['accessToken']

    st, _ = req('GET', '/api/auth/me', token=a)
    verificar('Perfil ADMIN', st, 200)
    st, _ = req('GET', '/api/admin/panel', token=a)
    verificar('Panel ADMIN', st, 200)
    st, _ = req('GET', '/api/admin/panel')
    verificar('ADMIN sin JWT bloqueado', st, 401)

    suffix = secrets.token_hex(5)
    trainer_email = f'entrenador.{suffix}@gymflow.local'
    client_email = f'cliente.{suffix}@gymflow.local'
    trainer_pw = secrets.token_urlsafe(20)
    client_pw = secrets.token_urlsafe(20)

    st, trainer = req('POST', '/api/admin/usuarios', {
        'nombre': 'Entrenador', 'apellido': 'Prueba', 'correo': trainer_email,
        'password': trainer_pw, 'rol': 'ENTRENADOR', 'telefono': None
    }, a)
    verificar('Crear ENTRENADOR', st, 201)
    st, tr_login = req('POST', '/api/auth/login', {'correo': trainer_email, 'password': trainer_pw})
    verificar('Login ENTRENADOR', st, 200)
    t = tr_login['accessToken']
    st, _ = req('GET', '/api/entrenador/panel', token=t)
    verificar('Panel ENTRENADOR', st, 200)
    st, _ = req('GET', '/api/admin/panel', token=t)
    verificar('Entrenador no accede a ADMIN', st, 403)

    st, client = req('POST', '/api/auth/registro', {
        'nombre': 'Cliente', 'apellido': 'Prueba', 'correo': client_email,
        'password': client_pw
    })
    verificar('Registro publico CLIENTE', st, 201)
    if client.get('rol') != 'CLIENTE':
        raise AssertionError('El registro publico no debe crear otro rol')
    print('OK  Registro publico fuerza rol CLIENTE')
    st, cl_login = req('POST', '/api/auth/login', {'correo': client_email, 'password': client_pw})
    verificar('Login CLIENTE', st, 200)
    c = cl_login['accessToken']
    st, _ = req('GET', '/api/cliente/panel', token=c)
    verificar('Panel CLIENTE', st, 200)
    st, _ = req('GET', '/api/entrenador/panel', token=c)
    verificar('Cliente no accede a ENTRENADOR', st, 403)
    st, _ = req('GET', '/api/admin/panel', token=c)
    verificar('Cliente no accede a ADMIN', st, 403)

    st, _ = req('POST', '/api/auth/registro', {
        'nombre': 'Cliente', 'apellido': 'Duplicado', 'correo': client_email,
        'password': client_pw
    })
    verificar('Correo duplicado bloqueado', st, 409)
    st, _ = req('POST', '/api/admin/usuarios', {
        'nombre': 'Admin', 'apellido': 'Ilegal', 'correo': f'admin.{suffix}@gymflow.local',
        'password': trainer_pw, 'rol': 'ADMIN'
    }, a)
    verificar('No crear ADMIN mediante API empleados', st, 400)

    st, disabled = req('PATCH', f'/api/admin/usuarios/{trainer["id"]}/estado',
                       {'estado': 'INACTIVO'}, a)
    verificar('Desactivar ENTRENADOR', st, 200)
    st, _ = req('POST', '/api/auth/login', {'correo': trainer_email, 'password': trainer_pw})
    verificar('Login ENTRENADOR inactivo bloqueado', st, 401)
    st, _ = req('GET', '/api/entrenador/panel', token=t)
    verificar('JWT anterior de inactivo rechazado', st, 401)

    st, _ = req('POST', '/api/auth/registro', {
        'nombre': 'A', 'apellido': 'B', 'correo': f'bad.{suffix}@gymflow.local',
        'password': 'short'
    })
    verificar('Contrasena corta invalidada', st, 400)

    print('\nPRUEBAS ETAPA 02 COMPLETADAS')
    print('Los usuarios de prueba quedan en PostgreSQL como evidencia.')

if __name__ == '__main__':
    try:
        main()
    except (OSError, ValueError, KeyError, AssertionError) as exc:
        print('Error:', exc)
        sys.exit(1)
