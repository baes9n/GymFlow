import { Component, OnInit, inject, signal } from '@angular/core';
import { QuickUserCreate } from '../shared/quick-user-create';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SearchPicker, SearchOption } from '../shared/search-picker';
import { ApiService } from '../shared/api.service';
import { AuthService } from '../core/auth.service';
import { TrainerRelation, User, apiError } from '../core/models';
@Component({ standalone: true, imports: [CommonModule, FormsModule, SearchPicker, QuickUserCreate], templateUrl: './links.html' })
export class Links implements OnInit {
    auth = inject(AuthService);
    private api = inject(ApiService);
    users = signal<User[]>([]);
    relations = signal<TrainerRelation[]>([]);
    busy = signal(false);
    loading = signal(true);
    notice = signal('');
    error = signal('');
    quickRole: 'CLIENTE' | 'ENTRENADOR' | null = null;
    userCreated(u:User) {
        this.users.update(list=>[...list.filter(x=>x.id!==u.id),u]);
        if(u.rol==='ENTRENADOR') { this.trainerId=u.id; this.loadLinks(false); }
        else { this.clientId=u.id; }
        this.quickRole=null;
        this.notice.set(`${u.rol==='ENTRENADOR'?'Entrenador':'Cliente'} creado y seleccionado.`);
    }
    trainerId = 0;
    clientId = 0;
    ngOnInit() {
        if (this.auth.role() !== 'ADMIN') {
            this.loading.set(false);
            return;
        }
        this.api.users().subscribe({
            next: users => {
                this.users.set(users);
                const first = this.trainers[0];
                if (first) {
                    this.trainerId = first.id;
                    this.loadLinks();
                }
                else
                    this.loading.set(false);
            }, error: e => this.fail(e)
        });
    }
    get trainers() { return this.users().filter(u => u.rol === 'ENTRENADOR' && u.estado === 'ACTIVO'); }
    get trainerOptions(): SearchOption[] {
        return this.trainers.map(t => ({ id: t.id, label: `${t.nombre} ${t.apellido}`, detail: t.correo }));
    }
    get availableClientOptions(): SearchOption[] {
        const linked = new Set(this.relations().map(r => r.clienteId));
        return this.users()
            .filter(u => u.rol === 'CLIENTE' && u.estado === 'ACTIVO' && !linked.has(u.id))
            .map(u => ({ id: u.id, label: `${u.nombre} ${u.apellido}`, detail: u.correo }));
    }
    loadLinks(resetClient = true) {
        if (resetClient) this.clientId = 0;
        this.relations.set([]);
        if (!this.trainerId) {
            this.loading.set(false);
            return;
        }
        this.loading.set(true);
        this.api.adminTrainerClients(Number(this.trainerId)).subscribe({
            next: p => { this.relations.set(p.content); this.loading.set(false); }, error: e => this.fail(e)
        });
    }
    sync() {
        if (this.busy()) return;
        this.api.users().subscribe({ next: users => this.users.set(users) });
        if (this.trainerId) {
            this.api.adminTrainerClients(Number(this.trainerId)).subscribe({
                next: page => this.relations.set(page.content),
                error: e => this.error.set(apiError(e))
            });
        }
    }
    link() {
        if (!this.trainerId || !this.clientId)
            return;
        this.busy.set(true);
        this.error.set('');
        this.notice.set('');
        this.api.linkTrainerClient(Number(this.trainerId), Number(this.clientId)).subscribe({
            next: () => { this.busy.set(false); this.notice.set('Alumno vinculado al entrenador.'); this.loadLinks(); },
            error: e => this.fail(e)
        });
    }
    unlink(relation: TrainerRelation) {
        if (!confirm(`¿Desvincular a ${relation.clienteNombre} ${relation.clienteApellido}? Su historial no se borrará.`))
            return;
        this.busy.set(true);
        this.error.set('');
        this.notice.set('');
        this.api.unlinkTrainerClient(Number(this.trainerId), relation.clienteId).subscribe({
            next: () => { this.busy.set(false); this.notice.set('Vínculo desactivado. El historial deportivo se conserva.'); this.loadLinks(); },
            error: e => this.fail(e)
        });
    }
    private fail(e: unknown) { this.error.set(apiError(e)); this.loading.set(false); this.busy.set(false); }
}
