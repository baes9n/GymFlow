import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/auth.guard';
import { Landing } from './pages/landing';
import { Login } from './pages/login';
import { Register } from './pages/register';
import { Shell } from './pages/shell';
import { Dashboard } from './pages/dashboard';
import { Plans } from './pages/plans';
import { Users } from './pages/users';
import { Attendance } from './pages/attendance';
import { Sport } from './pages/sport';
import { Progress } from './pages/progress';
import { Links } from './pages/links';
import { Students } from './pages/students';
import { Cash } from './pages/cash';
import { Business } from './pages/business';
import { Profile } from './pages/profile';
import { Premium } from './pages/premium';
import { AccessTerminals } from './pages/access-terminals';
import { AccessKiosk } from './pages/access-kiosk';
import {ConfirmEmail} from './pages/confirm-email';
import {VerifyAccount} from './pages/verify-account';
import {ActivateAccount} from './pages/activate-account';
import {Nutrition} from './pages/nutrition';
import { ForgotPassword } from './pages/forgot-password';
import { Notifications } from './pages/notifications';
import { ResetPassword } from './pages/reset-password';
export const routes: Routes = [
    { path: '', pathMatch: 'full', redirectTo: 'inicio' },
    { path: 'inicio', component: Landing },
    { path: 'ingresar', component: Login, canActivate: [guestGuard] },
    { path: 'registro', component: Register, canActivate: [guestGuard] },
    { path: 'verifica-tu-correo', component: VerifyAccount },
    { path: 'olvide-mi-contrasena', component: ForgotPassword },
    { path: 'restablecer-contrasena', component: ResetPassword },
    { path: 'verificar-cuenta', component: ActivateAccount },
    { path: 'terminal', component: AccessKiosk },
    { path:'confirmar-correo',component:ConfirmEmail },
    {
        path: 'sistema', component: Shell, canActivate: [authGuard], children: [
            { path: '', pathMatch: 'full', redirectTo: 'panel' },
            { path: 'panel', component: Dashboard }, { path: 'planes', component: Plans },
            { path: 'negocio', component: Business, canActivate: [roleGuard], data: { roles: ['ADMIN'] } },
            { path: 'perfil', component: Profile },
            { path: 'notificaciones', component: Notifications },
            { path:'alimentacion',component:Nutrition,canActivate:[roleGuard],data:{roles:['CLIENTE','ENTRENADOR']} },
            { path: 'mi-acceso', redirectTo: 'panel' },
            { path: 'premium', component: Premium, canActivate: [roleGuard], data: {roles:['CLIENTE']} },
            { path: 'terminales', component: AccessTerminals, canActivate: [roleGuard], data: {roles:['ADMIN']} },
            { path: 'caja', component: Cash, canActivate: [roleGuard], data: { roles: ['ADMIN'] } },
            { path: 'usuarios', component: Users, canActivate: [roleGuard], data: { roles: ['ADMIN'] } }, { path: 'asignaciones', component: Links, canActivate: [roleGuard], data: { roles: ['ADMIN'] } }, { path: 'alumnos', component: Students, canActivate: [roleGuard], data: { roles: ['ENTRENADOR'] } }, { path: 'asistencias', component: Attendance, canActivate: [roleGuard], data: { roles: ['ADMIN', 'CLIENTE'] } },
            { path: 'rutinas', component: Sport, canActivate: [roleGuard], data: { roles: ['ENTRENADOR', 'CLIENTE'] } }, { path: 'progreso', component: Progress, canActivate: [roleGuard], data: { roles: ['CLIENTE'] } }
        ]
    }, { path: '**', redirectTo: 'inicio' }
];
