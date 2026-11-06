import { ModalFocus } from '../shared/modal-focus';
import { Component, OnInit, inject, signal, HostListener } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../shared/api.service';
import { AuthService } from '../core/auth.service';
import { User, BillingProfile, apiError } from '../core/models';
@Component({ standalone: true, imports: [CommonModule, FormsModule, ModalFocus], templateUrl: './users.html' })
export class Users implements OnInit {
    @HostListener('document:keydown.escape')
    dismissDialog() { if (!this.saving())
        this.showCreate = false;
      if(this.editBilling()) this.editBilling.set(null); }
    auth = inject(AuthService);
    private api = inject(ApiService);
    users = signal<User[]>([]);
    loading = signal(true);
    saving = signal(false);
    error = signal('');
    notice = signal('');
    search = '';
    showCreate = false;
    editBilling = signal<User|null>(null);
    billing:BillingProfile={tipoDocumento:'CEDULA',numeroDocumento:'',provincia:'',ciudad:'',direccion:'',telefono:''};
    startBilling(u:User){this.editBilling.set(u);this.billing={tipoDocumento:u.tipoDocumento||'CEDULA',numeroDocumento:u.numeroDocumento||'',provincia:u.provincia||'',ciudad:u.ciudad||'',direccion:u.direccion||'',telefono:u.telefono||''};this.error.set('');}
    closeBilling(){if(!this.saving())this.editBilling.set(null);}
    saveBilling(){const u=this.editBilling();if(!u)return;this.saving.set(true);this.api.updateBilling(u.id,this.billing).subscribe({next:()=>{this.editBilling.set(null);this.saving.set(false);this.notice.set('Datos de facturación actualizados');this.reload();},error:e=>{this.error.set(apiError(e));this.saving.set(false);}});}

  get maxDate(): string {
    const hoy = new Date();
    const limite = new Date(hoy.getFullYear() - 18, hoy.getMonth(), hoy.getDate());
    const yyyy = limite.getFullYear();
    const mm = String(limite.getMonth() + 1).padStart(2, '0');
    const dd = String(limite.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }
    page = 0;
    readonly pageSize = 8;
    get totalPages() { return Math.max(1, Math.ceil(this.filtered.length / this.pageSize)); }
    get pagedUsers() { return this.filtered.slice(this.page * this.pageSize, (this.page + 1) * this.pageSize); }
    changePage(delta: number) { this.page = Math.max(0, Math.min(this.totalPages - 1, this.page + delta)); }
    filterRole: 'TODOS' | 'CLIENTE' | 'ENTRENADOR' = 'TODOS';
    form = { nombre: '', apellido: '', correo: '', password: '', fechaNacimiento:'', telefono: '', rol: 'ENTRENADOR' as 'ENTRENADOR' | 'CLIENTE',tipoDocumento:'CEDULA',numeroDocumento:'',provincia:'',ciudad:'',direccion:'' };
    get filtered() { const q = this.search.toLowerCase().trim(); return this.users().filter(u => (this.filterRole === 'TODOS' || u.rol === this.filterRole) && (!q || `${u.nombre} ${u.apellido} ${u.correo}`.toLowerCase().includes(q))); }
    countRole(role: 'ENTRENADOR' | 'CLIENTE') { return this.users().filter(u => u.rol === role).length; }
    ngOnInit() { this.reload(); }
    reload() { if (this.auth.role() !== 'ADMIN')
        return; if(this.loading()) this.loading.set(true); this.api.users().subscribe({ next: r => { this.users.set(r); this.page = Math.min(this.page, this.totalPages - 1); this.loading.set(false); }, error: e => { this.error.set(apiError(e)); this.loading.set(false); } }); }
    create() {
      if(this.form.rol==='CLIENTE'&&!this.form.fechaNacimiento){this.error.set('Ingresa la fecha de nacimiento del cliente');return;}
      if (this.form.fechaNacimiento && this.form.fechaNacimiento > this.maxDate) {
        this.error.set('El usuario debe tener al menos 18 años.');
        return;
      }
      this.saving.set(true);this.error.set('');
      const payload={...this.form,fechaNacimiento:this.form.fechaNacimiento||undefined,
        tipoDocumento:undefined,numeroDocumento:undefined,provincia:undefined,ciudad:undefined,direccion:undefined};
      this.api.createUser(payload).subscribe({ next: () => { this.notice.set('Usuario creado.'); this.showCreate = false; this.saving.set(false); this.form = { nombre: '', apellido: '', correo: '', password: '', fechaNacimiento:'', telefono: '', rol: 'ENTRENADOR',tipoDocumento:'CEDULA',numeroDocumento:'',provincia:'',ciudad:'',direccion:'' }; this.reload(); }, error: e => { this.error.set(apiError(e)); this.saving.set(false); } }); }
    toggle(u: User) { if (u.id === this.auth.user()?.id)
        return; this.api.toggleUser(u.id, u.estado === 'ACTIVO' ? 'INACTIVO' : 'ACTIVO').subscribe({ next: () => { this.notice.set('Estado actualizado.'); this.reload(); }, error: e => this.error.set(apiError(e)) }); }
}
