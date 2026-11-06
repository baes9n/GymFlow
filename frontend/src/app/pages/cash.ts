import { ModalFocus } from '../shared/modal-focus';
import { QuickUserCreate } from '../shared/quick-user-create';
import { Component, OnInit, HostListener, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {ReceiptDocument} from '../shared/receipt-document';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { ApiService } from '../shared/api.service';
import { AuthService } from '../core/auth.service';
import { SearchPicker, SearchOption } from '../shared/search-picker';
import { User, Plan, Payment, Checkout, ChangeQuote, MembershipChangeMode, CashSummary, Receipt, BillingProfile, apiError } from '../core/models';
import {quoteUi} from '../shared/pricing';


@Component({standalone:true,imports:[CommonModule,FormsModule,SearchPicker,ReceiptDocument, ModalFocus, QuickUserCreate],templateUrl:'./cash.html'})
export class Cash implements OnInit {
  auth=inject(AuthService); private api=inject(ApiService);private route=inject(ActivatedRoute);
  users=signal<User[]>([]);plans=signal<Plan[]>([]);payments=signal<Payment[]>([]);
  summary=signal<CashSummary|null>(null);receipt=signal<Receipt|null>(null);
  result=signal<Checkout|null>(null);saving=signal(false);loading=signal(true);error=signal('');notice=signal('');
  quickClientOpen=false;
  activatingPlanId=signal<number|null>(null);
  showInactiveTiers=false;
  get inactiveTiers() { return this.plans().filter(p=>!p.activo&&p.nivel!=='LEGACY'); }
  clientCreated(u:User) {
    this.users.update(list=>[...list.filter(x=>x.id!==u.id),u]);
    this.chooseClient(u.id);
    this.quickClientOpen=false;
    this.notice.set('Cliente creado y seleccionado. Completa la ficha de facturación para cobrar.');
  }
  activateTier(p:Plan){
    if(this.activatingPlanId()!==null)return;
    this.activatingPlanId.set(p.id);this.error.set('');
    this.api.togglePlan(p.id,true).subscribe({
      next:updated=>{this.plans.update(xs=>xs.map(x=>x.id===p.id?updated:x));this.selectPlan(updated.id);this.activatingPlanId.set(null);this.showInactiveTiers=false;this.notice.set('Membresía activada y seleccionada.');},
      error:e=>{this.error.set(apiError(e));this.activatingPlanId.set(null);}
    });
  }
  clienteId=0;planId=0;periodoMeses=1;modalidadCambio:MembershipChangeMode='SOLO_RESTANTE';
  priceQuote=signal<ChangeQuote|null>(null);quoteLoading=signal(false);quoteError=signal('');
  private quoteSeq=0;private quoteKey='';
  get quoteReady(){return !!this.priceQuote()&&!this.quoteLoading()&&!this.quoteError()&&
    this.quoteKey===`${this.clienteId}:${this.planId}:${this.periodoMeses}:${this.modalidadCambio}`;}
  updateQuote(){const seq=++this.quoteSeq;this.quoteKey='';this.priceQuote.set(null);this.quoteError.set('');
    if(!this.clienteId||!this.planId){this.quoteLoading.set(false);return;}
    this.quoteLoading.set(true);
    const k=`${this.clienteId}:${this.planId}:${this.periodoMeses}:${this.modalidadCambio}`;
    this.api.quoteCash(this.clienteId,this.planId,this.periodoMeses,this.modalidadCambio).subscribe({next:q=>{
      if(seq!==this.quoteSeq)return;this.quoteKey=k;this.priceQuote.set(q);this.quoteLoading.set(false);
    },error:e=>{if(seq!==this.quoteSeq)return;this.quoteError.set(apiError(e));this.quoteLoading.set(false);}});
  }
  selectPlan(id:number){this.planId=id;this.periodoMeses=1;this.modalidadCambio='SOLO_RESTANTE';this.idem='';this.updateQuote();}
  setMonths(n:number){this.periodoMeses=n;this.idem='';this.updateQuote();}
  setMode(v:MembershipChangeMode){this.modalidadCambio=v;this.idem='';this.updateQuote();}
  recibidoUsd=0;observacion='';modoPrueba=false;private idem='';
  page=0;totalPages=1;filterClientId=0;showHistory=false;
  get clientOptions():SearchOption[]{return this.users().filter(u=>u.rol==='CLIENTE'&&u.estado==='ACTIVO').map(u=>({id:u.id,label:`${u.nombre} ${u.apellido}`,detail:u.correo}));}
  get planOptions():SearchOption[]{return this.plans().filter(p=>p.activo&&p.nivel!=='LEGACY').map(p=>({id:p.id,label:p.nombre,detail:`$${p.precioUsd.toFixed(2)} · ${p.duracionDias} días`}));}
  get total(){return this.priceQuote()?.totalUsd??0;}
  get chosenPlan(){return this.plans().find(p=>p.id===this.planId)||null;}
  get chosenClient(){return this.users().find(u=>u.id===this.clienteId)||null;}
  get buyerComplete(){const u=this.chosenClient;return !!(u?.tipoDocumento&&u?.numeroDocumento&&u?.provincia&&u?.ciudad&&u?.direccion);}
  billing:BillingProfile={tipoDocumento:'CEDULA',numeroDocumento:'',provincia:'',ciudad:'',direccion:'',telefono:''};
  chooseClient(id:number){this.clienteId=id;this.idem='';this.updateQuote();
    const u=this.chosenClient;
    this.billing={tipoDocumento:u?.tipoDocumento||'CEDULA',numeroDocumento:u?.numeroDocumento||'',provincia:u?.provincia||'',ciudad:u?.ciudad||'',direccion:u?.direccion||'',telefono:u?.telefono||''};
  }
  get billingValid(){const b=this.billing;const d=(b.numeroDocumento||'').trim();
    return (b.tipoDocumento==='CEDULA'?/^[0-9]{10}$/.test(d):b.tipoDocumento==='RUC'?/^[0-9]{13}$/.test(d):/^[A-Za-z0-9-]{5,20}$/.test(d))
      &&!!b.provincia?.trim()&&!!b.ciudad?.trim()&&!!b.direccion?.trim();
  }
  clientName(id:number){const u=this.users().find(x=>x.id===id);return u?u.nombre+' '+u.apellido:'Cliente #'+id;}
  print(){window.print();}
  get change(){return Math.max(0,Number(this.recibidoUsd)-Number(this.total));}
  get canCollect(){return !!this.clienteId&&(this.buyerComplete||this.billingValid)&&!!this.chosenPlan&&Number(this.recibidoUsd)>=this.total&&this.quoteReady&&!this.saving();}
  ngOnInit(){ if(this.auth.role()!=='ADMIN'){this.loading.set(false);return;}
    const id=Number(this.route.snapshot.queryParamMap.get('pago'));
    if(Number.isSafeInteger(id)&&id>0)this.showReceipt(id);
    this.reload();this.api.users().subscribe({next:r=>this.users.set(r),error:e=>this.fail(e)});this.api.adminTiers().subscribe({next:r=>this.plans.set(r),error:e=>this.fail(e)});}
  sync(){
    if(this.saving()) return;
    this.reload();
    this.api.users().subscribe({next:r=>this.users.set(r)});
    this.api.adminTiers().subscribe({next:r=>this.plans.set(r)});
  }
  reload(){if(!this.payments().length && !this.summary()) this.loading.set(true);this.api.adminPayments(this.page,this.filterClientId||undefined).subscribe({next:r=>{this.payments.set(r.content);this.totalPages=r.totalPages||1;this.loading.set(false);},error:e=>this.fail(e)});this.api.adminCashSummary().subscribe({next:r=>this.summary.set(r),error:e=>this.error.set(apiError(e))});}
  setFilter(id:number){this.filterClientId=id;this.page=0;this.reload();}
  nextPage(delta:number){this.page=Math.max(0,Math.min(this.totalPages-1,this.page+delta));this.reload();}
  collect(){if(!this.canCollect)return;this.error.set('');this.notice.set('');this.saving.set(true);if(!this.idem)this.idem=crypto.randomUUID().replace(/-/g,'');
    if(!this.buyerComplete){
      this.api.updateBilling(this.clienteId,this.billing).subscribe({
        next:u=>{this.users.update(list=>list.map(x=>x.id===u.id?u:x));this.submitCash();},
        error:e=>this.fail(e)});
      return;
    }
    this.submitCash();
  }
  private submitCash(){
    this.api.collectCash({clienteId:this.clienteId,planId:this.planId,periodoMeses:this.periodoMeses,modalidadCambio:this.modalidadCambio,importeEsperadoUsd:this.total,recibidoUsd:Number(this.recibidoUsd),observacion:this.observacion,modoPrueba:this.modoPrueba,claveIdempotencia:this.idem}).subscribe({next:r=>{
      this.result.set(r);this.saving.set(false);this.idem='';this.chooseClient(0);this.selectPlan(0);this.recibidoUsd=0;this.observacion='';this.page=0;this.reload();
    },error:e=>{if((e as {status?:number})?.status===409)this.updateQuote();this.fail(e);}});
  }
  showReceipt(id:number){this.api.adminReceipt(id).subscribe({next:r=>this.receipt.set(r),error:e=>this.error.set(apiError(e))});}
  clearResult(){this.result.set(null);}
  @HostListener('document:keydown.escape') dismiss(){this.receipt.set(null);}
  private fail(e:unknown){this.error.set(apiError(e));this.saving.set(false);this.loading.set(false);}
}
