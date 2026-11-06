import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
export const authGuard: CanActivateFn = () => { const auth = inject(AuthService), router = inject(Router); return auth.isLoggedIn() ? true : router.createUrlTree(['/ingresar']); };
export const guestGuard: CanActivateFn = () => { const auth = inject(AuthService), router = inject(Router); return auth.isLoggedIn() ? router.createUrlTree(['/sistema/panel']) : true; };
export const roleGuard: CanActivateFn = (route) => { const auth = inject(AuthService); const router = inject(Router); const allowed = route.data['roles'] as string[] | undefined; return !allowed || (auth.role() && allowed.includes(auth.role()!)) ? true : router.createUrlTree(['/sistema/panel']); };
