import { AccessibilityTrigger } from '../shared/accessibility-trigger';
import {Component,inject,signal,OnInit} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterLink,ActivatedRoute} from '@angular/router';
import {ApiService} from '../shared/api.service';
import {AuthService} from '../core/auth.service';
import {apiError} from '../core/models';
@Component({standalone:true,imports: [CommonModule,RouterLink, AccessibilityTrigger],template:`
<main class="auth-shell" style="padding:8vh 18px"><section class="panel" style="max-width:520px;margin:auto;padding:32px">
<div class="gf-auth-access"><gf-accessibility-trigger /></div><h1>Confirmar correo</h1><p class="muted" *ngIf="!done()">Confirma el nuevo correo electrónico de tu cuenta GymFlow.</p>
<p class="alert success" role="status" *ngIf="done()">Correo actualizado. Inicia sesión con la nueva dirección.</p>
<p class="alert error" role="alert" *ngIf="error()">{{error()}}</p>
<button *ngIf="!done()" type="button" class="btn btn-primary" [disabled]="busy()||!token" (click)="confirm()">{{busy()?'Verificando…':'Confirmar correo'}}</button>
<a class="btn btn-soft" routerLink="/ingresar">Iniciar sesión</a></section></main>`})
export class ConfirmEmail implements OnInit{
 private api=inject(ApiService);private route=inject(ActivatedRoute);private auth=inject(AuthService);
 busy=signal(false);done=signal(false);error=signal('');token='';
 ngOnInit(){this.token=this.route.snapshot.queryParamMap.get('token')||'';
  if(!this.token)this.error.set('El enlace está incompleto');}
 confirm(){if(!this.token||this.busy())return;this.busy.set(true);this.error.set('');
  this.api.confirmEmail(this.token).subscribe({next:()=>{this.busy.set(false);this.done.set(true);this.auth.logout(false);this.token='';},
    error:e=>{this.busy.set(false);this.error.set(apiError(e));}});
 }
}
