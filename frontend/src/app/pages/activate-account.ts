import { AccessibilityTrigger } from '../shared/accessibility-trigger';
import {Component,inject,signal,OnInit} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterLink,ActivatedRoute} from '@angular/router';
import {AuthService} from '../core/auth.service';
import {apiError} from '../core/models';
@Component({standalone:true,imports: [CommonModule,RouterLink, AccessibilityTrigger],template:`
<main class="auth-wrap"><section class="auth-showcase"><a class="brand" routerLink="/inicio"><span class="brand-mark">G</span>gymflow.</a><div><span class="eyebrow" style="color:#85e2cd">BIENVENIDO</span><h1>Un paso <em>más.</em></h1><p>Protegemos tu acceso a GymFlow.</p></div></section>
<section class="auth-main"><div class="gf-auth-access"><gf-accessibility-trigger /></div><div class="auth-form"><span class="eyebrow">CONFIRMACIÓN</span><h2>Verificar correo</h2>
<p *ngIf="busy()" role="status" class="muted">Confirmando el enlace…</p>
<p *ngIf="done()" role="status" class="alert success">Correo verificado correctamente. Tu cuenta está activa.</p>
<p *ngIf="error()" role="alert" class="form-error">{{error()}}</p>
<a class="btn btn-primary btn-full" routerLink="/ingresar" *ngIf="done()">Iniciar sesión</a>
<a class="btn btn-soft btn-full" routerLink="/verifica-tu-correo" *ngIf="error()">Solicitar otro enlace</a>
</div></section></main>`})
export class ActivateAccount implements OnInit{
 private auth=inject(AuthService);private route=inject(ActivatedRoute);
 busy=signal(true);done=signal(false);error=signal('');
 ngOnInit(){const token=this.route.snapshot.queryParamMap.get('token')||'';
  if(!token){this.busy.set(false);this.error.set('El enlace de verificación está incompleto.');return;}
  this.auth.confirmarVerificacion(token).subscribe({
   next:()=>{this.busy.set(false);this.done.set(true);},
   error:e=>{this.busy.set(false);this.error.set(apiError(e));}
  });
 }
}
