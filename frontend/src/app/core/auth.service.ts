import { Injectable, computed, signal, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { LoginResponse, User, Tier } from './models';
const TOKEN = 'gymflow_token';
const PROFILE = 'gymflow_profile';
@Injectable({ providedIn: 'root' })
export class AuthService {
    private http = inject(HttpClient);
    private router = inject(Router);
    readonly membershipLevel = signal<Tier|null>(null);
    readonly token = signal<string | null>(sessionStorage.getItem(TOKEN));
    readonly user = signal<User | null>(this.cached());
    readonly isLoggedIn = computed(() => !!this.token() && !!this.user());
    readonly role = computed(() => this.user()?.rol || null);
    private cached(): User | null { try {
        return JSON.parse(sessionStorage.getItem(PROFILE) || 'null') as User | null;
    }
    catch {
        return null;
    } }
    login(correo: string, password: string) { return this.http.post<LoginResponse>('/api/auth/login', { correo, password }).pipe(tap(r => this.accept(r))); }
    register(datos: {
        nombre: string;
        apellido: string;
        correo: string;
        password: string;
        fechaNacimiento: string;
    }) { return this.http.post<{mensaje:string;correo:string;correoEnviado:boolean}>('/api/auth/registro', datos); }
    reenviarVerificacion(correo:string){return this.http.post<{mensaje:string}>('/api/auth/verificacion/reenviar',{correo});}
    confirmarVerificacion(token:string){return this.http.post<{mensaje:string}>('/api/auth/verificacion/confirmar',{token});}
    solicitarRecuperacion(correo: string) {
        return this.http.post<{mensaje:string}>('/api/auth/password/solicitar', {correo});
    }
    restablecerPassword(token: string, nuevaPassword: string) {
        return this.http.post<{mensaje:string}>('/api/auth/password/restablecer', {token, nuevaPassword});
    }
    replaceUser(u:User){this.user.set(u);sessionStorage.setItem(PROFILE,JSON.stringify(u));}
    refresh() { return this.http.get<User>('/api/auth/me').pipe(tap(u => { this.user.set(u); sessionStorage.setItem(PROFILE, JSON.stringify(u)); })); }
    private accept(r: LoginResponse) { sessionStorage.setItem(TOKEN, r.accessToken); sessionStorage.setItem(PROFILE, JSON.stringify(r.usuario)); this.token.set(r.accessToken); this.user.set(r.usuario); }
    logout(redirect = true) { sessionStorage.removeItem(TOKEN); sessionStorage.removeItem(PROFILE); this.token.set(null); this.user.set(null); this.membershipLevel.set(null); if (redirect)
        this.router.navigateByUrl('/ingresar'); }
}
