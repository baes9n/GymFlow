import { ModalFocus } from '../shared/modal-focus';
import {Component,inject,signal,OnInit} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {ApiService} from '../shared/api.service';
import {AccessTerminal} from '../core/access.models';
import {apiError} from '../core/models';
@Component({standalone:true,imports:[CommonModule,FormsModule,RouterLink,ModalFocus],templateUrl:'./access-terminals.html'})
export class AccessTerminals implements OnInit {
 private api=inject(ApiService);
 rows=signal<AccessTerminal[]>([]);pending=signal(false);error=signal('');notice=signal('');createdKey=signal('');terminalName='';showCreate=false;
 ngOnInit(){this.load();}
 load(){this.api.terminals().subscribe({next:r=>this.rows.set(r),error:e=>this.error.set(apiError(e))});}
 create(){if(!this.terminalName.trim()||this.pending())return;this.pending.set(true);this.error.set('');
  this.api.createTerminal(this.terminalName.trim()).subscribe({next:r=>{this.createdKey.set(r.claveUnaSolaVez);this.rows.update(x=>[r.terminal,...x]);this.terminalName='';this.pending.set(false);this.showCreate=false;},error:e=>{this.error.set(apiError(e));this.pending.set(false);}});
 }
 revoke(id:number){if(!confirm('¿Revocar esta terminal? No podrá registrar más ingresos.'))return;
  this.api.revokeTerminal(id).subscribe({next:r=>{this.rows.update(list=>list.map(t=>t.id===id?r:t));this.notice.set('Terminal revocada');},error:e=>this.error.set(apiError(e))});
 }
 dismiss(){this.createdKey.set('');}
}
