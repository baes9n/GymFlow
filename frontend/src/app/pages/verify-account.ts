import { AccessibilityTrigger } from '../shared/accessibility-trigger';
import {Component,inject,signal,OnInit} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {ActivatedRoute,RouterLink} from '@angular/router';
import {AuthService} from '../core/auth.service';
import {apiError} from '../core/models';
@Component({standalone:true,imports: [CommonModule,FormsModule,RouterLink, AccessibilityTrigger],template:`
<main class="auth-wrap"><section class="auth-showcase"><a class="brand" routerLink="/inicio"><span class="brand-mark">G</span>gymflow.</a><div><span class="eyebrow" style="color:#85e2cd">SEGURIDAD</span><h1>Tu cuenta, <em>protegida.</em></h1><p>Confirma tu correo para empezar.</p></div></section>
<section class="auth-main"><div class="gf-auth-access"><gf-accessibility-trigger /></div><a class="back-link" routerLink="/ingresar">← Volver al inicio de sesión</a><div class="auth-form">
<span class="eyebrow">ACTIVACIÓN DE CUENTA</span><h2>Revisa tu correo</h2>
<p class="muted">Enviamos un enlace de verificación a tu dirección. Abre el mensaje de GymFlow y selecciona «Verificar mi correo».</p>
<div class="form-grid" style="margin-top:24px"><div class="form-span"><label for="verify-email">Correo electrónico</label>
<input id="verify-email" type="email" [(ngModel)]="correo" name="correo" autocomplete="email" maxlength="254" placeholder="nombre@ejemplo.com" /></div></div>
<p *ngIf="error()" role="alert" class="form-error">{{error()}}</p>
<p *ngIf="message()" role="status" class="alert success">{{message()}}</p>
<button class="btn btn-primary btn-full" type="button" (click)="reenviar()" [disabled]="busy()||!correo.trim()">{{busy()?'Enviando…':'Reenviar correo de verificación'}}</button>
<p class="form-note">¿Ya activaste tu cuenta? <a routerLink="/ingresar">Iniciar sesión</a></p>
</div></section></main>
`})
export class VerifyAccount implements OnInit{
 private auth=inject(AuthService);private route=inject(ActivatedRoute);
 correo='';busy=signal(false);message=signal('');error=signal('');
 ngOnInit(){this.correo=this.route.snapshot.queryParamMap.get('correo')||'';
  if(this.route.snapshot.queryParamMap.get('envio')==='pendiente')
   this.error.set('Tu cuenta se creó, pero el correo no pudo enviarse. Reintenta cuando el servicio esté disponible.');}
 reenviar(){if(this.busy()||!this.correo.trim())return;
  this.busy.set(true);this.error.set('');this.message.set('');
  this.auth.reenviarVerificacion(this.correo.trim()).subscribe({
    next:r=>{this.busy.set(false);this.message.set(r.mensaje);},
    error:e=>{this.busy.set(false);this.error.set(apiError(e));}
  });
 }
}
