import { ModalFocus } from '../shared/modal-focus';
import { QuickUserCreate } from '../shared/quick-user-create';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SearchPicker, SearchOption } from '../shared/search-picker';
import { ApiService } from '../shared/api.service';
import { AuthService } from '../core/auth.service';
import { Attendance as AttendanceRecord, AttendanceSummary, User, apiError } from '../core/models';
@Component({ standalone: true, imports: [CommonModule, FormsModule, SearchPicker, ModalFocus, QuickUserCreate], templateUrl: './attendance.html' })
export class Attendance implements OnInit {
    auth = inject(AuthService);
    private api = inject(ApiService);
    rows = signal<AttendanceRecord[]>([]);
    summary = signal<AttendanceSummary | null>(null);
    adminSummary = signal<{
        ingresosRegistrados: number;
    } | null>(null);
    loading = signal(true);
    saving = signal(false);
    notice = signal('');
    error = signal('');
    clientOptions = signal<User[]>([]);
    clienteId: number | null = null;
    manualOpen = false;
    quickClientOpen = false;
    clientCreated(user:User) {
        this.clientOptions.update(list=>[...list.filter(u=>u.id!==user.id),user]);
        this.clienteId=user.id;
        this.quickClientOpen=false;
        this.notice.set('Cliente creado y seleccionado. El ingreso se registra solo después de confirmarlo.');
    }
    get clientSearchOptions(): SearchOption[] {
        return this.clientOptions()
            .filter(u => u.rol === 'CLIENTE' && u.estado === 'ACTIVO')
            .map(u => ({ id: u.id, label: `${u.nombre} ${u.apellido}`, detail: u.correo }));
    }
    clientName(id: number) { const c = this.clientOptions().find(u => u.id === id); return c ? `${c.nombre} ${c.apellido}` : 'Cliente #' + id; }
    ngOnInit() { this.reload(); }
    reload() { if(this.loading()) this.loading.set(true); this.error.set(''); if (this.auth.role() === 'ADMIN') {
        this.api.adminAttendance().subscribe({ next: r => { this.rows.set(r.content); this.loading.set(false); }, error: e => this.fail(e) });
        this.api.adminAttendanceSummary().subscribe({ next: r => this.adminSummary.set(r), error: e => this.error.set(apiError(e)) });
        this.api.users().subscribe({ next: r => this.clientOptions.set(r), error: e => this.error.set(apiError(e)) });
    }
    else if (this.auth.role() === 'CLIENTE') {
        this.api.myAttendance().subscribe({ next: r => { this.rows.set(r.content); this.loading.set(false); }, error: e => this.fail(e) });
        this.api.myAttendanceSummary().subscribe({ next: r => this.summary.set(r) });
    }
    else
        this.loading.set(false); }
    mark() { if (!this.clienteId)
        return; this.saving.set(true); this.error.set(''); this.api.attend(Number(this.clienteId)).subscribe({ next: () => { this.saving.set(false); this.notice.set('Ingreso excepcional registrado.'); this.manualOpen=false; this.clienteId = null; this.reload(); }, error: e => this.fail(e) }); }
    private fail(e: unknown) { this.error.set(apiError(e)); this.loading.set(false); this.saving.set(false); }
}
