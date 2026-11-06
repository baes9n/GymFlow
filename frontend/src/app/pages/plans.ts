import { ModalFocus } from '../shared/modal-focus';
import { Component, OnInit, inject, signal, HostListener } from '@angular/core';
import { CommonModule } from '@angular/common';
import {ReceiptDocument} from '../shared/receipt-document';
import { FormsModule } from '@angular/forms';
import {Router,ActivatedRoute} from '@angular/router';
import { ApiService } from '../shared/api.service';
import { AuthService } from '../core/auth.service';
import {quoteUi,tierOrder,tierBenefits} from '../shared/pricing';
import { Plan, Checkout, MyMembership, Payment, ChangeQuote, MembershipChangeMode, Tier, MembershipClient, Page, BillingProfile, apiError } from '../core/models';
@Component({ standalone: true, imports: [CommonModule, FormsModule, ReceiptDocument, ModalFocus], templateUrl: './plans.html' })
export class Plans implements OnInit {
    @HostListener('document:keydown.escape')
    dismissDialog() { if (this.receipt())
        this.closeReceipt();
    else if (this.showEditor)
        this.closeEditor();
    else if (this.selected())
        this.closeCheckout();
    else if (this.detailsPlan()) this.detailsPlan.set(null);
    else if (this.showHistory) this.showHistory=false;
    else if (this.membersOpen) this.membersOpen=false; }
    currentYear = new Date().getFullYear();
    auth = inject(AuthService);
    private api = inject(ApiService);
    private router=inject(Router);
    private route=inject(ActivatedRoute);
    private requestedPaymentId=Number(this.route.snapshot.queryParamMap.get('pago'))||0;
    get billingComplete(){const u=this.auth.user();return !!(u?.tipoDocumento&&u?.numeroDocumento&&u?.provincia&&u?.ciudad&&u?.direccion);}
    billingStep=false;
    billing:BillingProfile={tipoDocumento:'CEDULA',numeroDocumento:'',provincia:'',ciudad:'',direccion:'',telefono:''};
    get billingValid(){const b=this.billing;
      const doc=(b.numeroDocumento||'').trim();
      const validDoc=b.tipoDocumento==='CEDULA'?/^[0-9]{10}$/.test(doc):b.tipoDocumento==='RUC'?/^[0-9]{13}$/.test(doc):/^[A-Za-z0-9-]{5,20}$/.test(doc);
      return validDoc&&!!b.provincia?.trim()&&!!b.ciudad?.trim()&&!!b.direccion?.trim();
    }
    saveBilling(){
      if(this.saving()||!this.billingValid)return;
      this.saving.set(true);this.error.set('');
      this.api.saveMyBilling(this.billing).subscribe({next:u=>{
        this.auth.replaceUser(u);this.saving.set(false);this.billingStep=false;
      },error:e=>this.fail(e)});
    }
    memberSummary=signal<Record<'BASIC'|'PLUS'|'PREMIUM'|'LEGACY',number>>({BASIC:0,PLUS:0,PREMIUM:0,LEGACY:0});
    plans = signal<Plan[]>([]);
    readonly durations=[1,3,12];
    periodMonths=1;
    upgradeMode:MembershipChangeMode='SOLO_RESTANTE';
    priceQuote=signal<ChangeQuote|null>(null);
    quoteLoading=signal(false);
    quoteError=signal('');
    private quoteSeq=0;
    private quoteKey='';
    get isUpgrade(){if(this.priceQuote()?.tipoOperacion==='MEJORA')return true;
      const p=this.selected();const m=this.membership()?.membresia;
      return !!p&&!!m&&m.estado==='ACTIVA'&&p.id!==m.planId&&tierOrder(p.nivel)>tierOrder(m.nivelContratado);}
    get priceReady(){return !!this.priceQuote()&&!this.quoteLoading()&&!this.quoteError()&&
      this.quoteKey===`${this.selected()?.id}:${this.periodMonths}:${this.upgradeMode}`;}
    refreshQuote(){const p=this.selected();const seq=++this.quoteSeq;
      this.priceQuote.set(null);this.quoteError.set('');this.quoteKey='';
      if(!p){this.quoteLoading.set(false);return;}
      this.quoteLoading.set(true);
      this.api.quoteChange(p.id,this.periodMonths,this.upgradeMode).subscribe({next:q=>{
        if(seq!==this.quoteSeq)return;
        this.priceQuote.set(q);this.quoteKey=`${p.id}:${this.periodMonths}:${this.upgradeMode}`;this.quoteLoading.set(false);
      },error:e=>{if(seq!==this.quoteSeq)return;this.quoteError.set(apiError(e));this.quoteLoading.set(false);}});
    }
    setUpgradeMode(v:MembershipChangeMode){this.upgradeMode=v;this.idemKey='';this.refreshQuote();}
    setPeriod(v:number){this.periodMonths=v;this.idemKey='';this.refreshQuote();}
    showLegacy=false;
    detailsPlan=signal<Plan|null>(null);
    showHistory=false;
    membersOpen=false;
    membersLevel=''; membersSearch=''; membersPage=0;
    members=signal<Page<MembershipClient>|null>(null);
    membersLoading=signal(false);
    openMembers(level=''){
      this.membersOpen=true;this.membersLevel=level;this.membersSearch='';this.membersPage=0;this.fetchMembers();
    }
    fetchMembers(){
      if(this.auth.role()!=='ADMIN')return;
      this.membersLoading.set(true);
      this.api.activeMembers(this.membersPage,this.membersLevel,this.membersSearch).subscribe({
        next:r=>{this.members.set(r);this.membersLoading.set(false);},
        error:e=>{this.error.set(apiError(e));this.membersLoading.set(false);}
      });
    }
    searchMembers(){this.membersPage=0;this.fetchMembers();}
    changeMembersPage(delta:number){
      const max=Math.max(0,(this.members()?.totalPages||1)-1);
      this.membersPage=Math.max(0,Math.min(max,this.membersPage+delta));this.fetchMembers();
    }
    legacyRows=signal<Plan[]>([]);legacyPage=0;legacyTotalPages=1;legacyTotal=0;legacySearch='';
    loadLegacy(){this.api.oldPlans(this.legacyPage,this.legacySearch).subscribe({
      next:r=>{this.legacyRows.set(r.content);this.legacyTotalPages=r.totalPages||1;this.legacyTotal=r.totalElements;},
      error:e=>this.error.set(apiError(e))});
    }
    changeLegacy(delta:number){this.legacyPage=Math.max(0,Math.min(this.legacyTotalPages-1,this.legacyPage+delta));this.loadLegacy();}
    searchLegacy(){this.legacyPage=0;this.loadLegacy();}

    get availableTiers(){return this.plans().filter(p=>p.nivel!=='LEGACY'&&p.activo).sort((a,b)=>tierOrder(a.nivel)-tierOrder(b.nivel));}
    get managedTiers(){return this.plans().filter(p=>p.nivel!=='LEGACY').sort((a,b)=>tierOrder(a.nivel)-tierOrder(b.nivel));}
    get legacyPlans(){return this.legacyRows();}
    benefits(t:Tier){return tierBenefits(t);}
    amount(p:Plan|null|undefined,months=this.periodMonths){return quoteUi(p,months);}
    canChoose(p:Plan){
      const m=this.membership()?.membresia;
      return !m||m.estado!=='ACTIVA'||p.id===m.planId||tierOrder(p.nivel)>tierOrder(m.nivelContratado);
    }
    purchaseLabel(p:Plan){const m=this.membership()?.membresia;
      return m?.estado==='ACTIVA'&&m.planId===p.id?'Renovar membresía':m?.estado==='ACTIVA'?'Mejorar membresía':'Contratar plan';}

    membership = signal<MyMembership | null>(null);
    payments = signal<Payment[]>([]);
    loading = signal(true);
    saving = signal(false);
    error = signal('');
    notice = signal('');
    checkoutResult = signal<Checkout | null>(null);
    selected = signal<Plan | null>(null);
    card = {numeroPrueba:'',titular:'',vencimientoMes:12,vencimientoAnio:new Date().getFullYear()+1,cvvPrueba:''};
    receipt = signal<import('../core/models').Receipt|null>(null);
    private idemKey = '';
    editing: number | null = null;
    showEditor = false;
    search = '';
    filterMode: 'TODOS' | 'ACTIVOS' | 'INACTIVOS' = 'TODOS';
    page = 0;
    readonly pageSize = 6;
    get totalPages() { return Math.max(1, Math.ceil(this.filteredPlans.length / this.pageSize)); }
    get pagedPlans() { return this.filteredPlans.slice(this.page * this.pageSize, (this.page + 1) * this.pageSize); }
    changePage(delta: number) { this.page = Math.max(0, Math.min(this.totalPages - 1, this.page + delta)); }
    form = { nombre: '', descripcion: '', precioUsd: 25, duracionDias: 30 };
    get filteredPlans() { const q = this.search.toLocaleLowerCase().trim(); return this.plans().filter(p => (this.filterMode === 'TODOS' || (this.filterMode === 'ACTIVOS' ? p.activo : !p.activo)) && (!q || `${p.nombre} ${p.descripcion || ''}`.toLocaleLowerCase().includes(q))); }
    openCreate() { this.clearForm(); this.error.set(''); this.error.set(''); this.showEditor = true; }
    closeEditor() { if (!this.saving())
        this.showEditor = false; }
    ngOnInit() { this.reload();
      if(this.auth.role()==='CLIENTE'&&this.requestedPaymentId>0){
        this.api.myReceipt(this.requestedPaymentId).subscribe({
          next:r=>this.receipt.set(r),error:()=>{this.showHistory=true;this.notice.set('El comprobante ya no está disponible; revisa tu historial de pagos.');}
        });
      }
    }
    reload() {
      if(this.loading()) this.loading.set(true); this.error.set('');
      if(this.auth.role()==='ADMIN') {
        this.api.membershipSummary().subscribe({next:r=>this.memberSummary.set(r)});
        this.api.adminTiers().subscribe({next:tiers=>{this.plans.set(tiers);this.loading.set(false);},error:e=>this.fail(e)});
        // Los planes antiguos siguen en PostgreSQL; no se consultan en la pantalla comercial.
      } else {
        this.api.tiers().subscribe({next:t=>{this.plans.set(t);this.loading.set(false);},error:e=>this.fail(e)});
        if(this.auth.role()==='CLIENTE') this.refreshClient();
      }
    }
    refreshClient() { this.api.membership().subscribe({ next: r => {this.membership.set(r); this.auth.membershipLevel.set(r.membresia?.nivelContratado||null);} }); this.api.payments().subscribe({ next: r => this.payments.set(r.content) }); }
    private fail(e: unknown) { this.error.set(apiError(e)); this.loading.set(false); this.saving.set(false); }
    startEdit(p: Plan) { this.editing = p.id; this.form = { nombre: p.nombre, descripcion: p.descripcion || '', precioUsd: p.precioUsd, duracionDias: p.duracionDias }; this.error.set(''); this.showEditor = true; }
    clearForm() { this.editing = null; this.form = { nombre: '', descripcion: '', precioUsd: 25, duracionDias: 30 }; }
    save() { if (this.saving())
        return; this.saving.set(true); this.error.set(''); const payload = { ...this.form, precioUsd: Number(this.form.precioUsd), duracionDias: Number(this.form.duracionDias) }; const obs = this.editing ? this.api.updatePlan(this.editing, payload) : this.api.createPlan(payload); obs.subscribe({ next: () => { this.saving.set(false); this.notice.set('Plan guardado correctamente.'); this.showEditor = false; this.clearForm(); this.reload(); }, error: e => this.fail(e) }); }
    toggle(p: Plan) { this.api.togglePlan(p.id, !p.activo).subscribe({ next: () => { this.notice.set('Estado actualizado.'); this.reload(); }, error: e => this.fail(e) }); }
    choose(p: Plan) { if(!this.canChoose(p)) {this.error.set('Podrás cambiar a este plan cuando finalice tu membresía actual.');return;} this.billingStep=!this.billingComplete;
      const u=this.auth.user();
      this.billing={tipoDocumento:u?.tipoDocumento||'CEDULA',numeroDocumento:u?.numeroDocumento||'',provincia:u?.provincia||'',ciudad:u?.ciudad||'',direccion:u?.direccion||'',telefono:u?.telefono||''};
      this.selected.set(p); this.periodMonths=1; this.upgradeMode='SOLO_RESTANTE';this.refreshQuote(); this.card = {numeroPrueba:'',titular:'',vencimientoMes:12,vencimientoAnio:new Date().getFullYear()+1,cvvPrueba:''}; this.receipt.set(null); this.idemKey = ''; this.checkoutResult.set(null); this.error.set(''); }
    closeCheckout() { if (!this.saving()) {
        this.selected.set(null);this.priceQuote.set(null);this.quoteSeq++;
        this.billingStep=false;
        this.idemKey = '';
    } }
    sampleCard(outcome:'APROBAR'|'RECHAZAR') {
        this.card.numeroPrueba = outcome==='APROBAR'?'4242424242424242':'4000000000000002';
        this.card.cvvPrueba='123';
        this.card.titular='CLIENTE PRUEBA';
        this.card.vencimientoMes=12;
        this.card.vencimientoAnio=new Date().getFullYear()+1;
    }
    get cardValid() {
        return /^(4242424242424242|4000000000000002)$/.test(this.card.numeroPrueba.replace(/\s/g,''))
            && this.card.titular.trim().length>=3 && /^(123)$/.test(this.card.cvvPrueba)
            && this.card.vencimientoMes>=1 && this.card.vencimientoMes<=12
            && this.card.vencimientoAnio>=new Date().getFullYear();
    }
    pay() {
        const p = this.selected();
        if (!p || this.saving() || !this.cardValid || !this.priceReady) return;
        if (!this.idemKey) this.idemKey = crypto.randomUUID().replace(/-/g,'');
        this.saving.set(true); this.error.set('');
        this.api.checkoutCard({...this.card,numeroPrueba:this.card.numeroPrueba.replace(/\s/g,''),planId:p.id,periodoMeses:this.periodMonths,modalidadCambio:this.upgradeMode,importeEsperadoUsd:this.priceQuote()!.totalUsd,claveIdempotencia:this.idemKey})
            .subscribe({ next:r=>{
                this.checkoutResult.set(r);this.saving.set(false);this.idemKey='';
                this.card={numeroPrueba:'',titular:'',vencimientoMes:12,vencimientoAnio:new Date().getFullYear()+1,cvvPrueba:''};
                this.refreshClient();this.reload();
            },error:e=>{if((e as {status?:number})?.status===409)this.refreshQuote();this.fail(e);}});
    }
    showReceipt(paymentId:number){this.error.set('');this.api.myReceipt(paymentId).subscribe({next:r=>this.receipt.set(r),error:e=>this.error.set(apiError(e))});}
    closeReceipt(){this.receipt.set(null);}
    printReceipt(){window.print();}
}
