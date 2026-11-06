import { HttpInterceptorFn, HttpErrorResponse, HttpResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, tap, throwError } from 'rxjs';
import { LiveDataService } from '../shared/live-data.service';
import { AuthService } from './auth.service';
export const authInterceptor: HttpInterceptorFn = (req, next) => {
    const auth = inject(AuthService), token = auth.token();
    const live = inject(LiveDataService);
    const isTerminalCall = req.url.startsWith('/api/acceso/registrar');
    const isPublicAuth = ['/api/auth/login','/api/auth/registro','/api/auth/verificacion/reenviar','/api/auth/verificacion/confirmar','/api/auth/correo/confirmar','/api/auth/password/solicitar','/api/auth/password/restablecer'].includes(req.url);
    const outgoing = token && !isTerminalCall && !isPublicAuth ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
    return next(outgoing).pipe(
      tap(event => {
        if (event instanceof HttpResponse && event.ok &&
            ['POST', 'PUT', 'PATCH', 'DELETE'].includes(req.method) &&
            req.url.startsWith('/api/') && !req.url.includes('/api/cliente/acceso/qr')) {
          live.notifyChanged();
        }
      }),
      catchError((e: HttpErrorResponse) => {
        if (e.status === 401 && !!token && !isTerminalCall && !isPublicAuth)
            auth.logout();
        return throwError(() => e);
    }));
};
