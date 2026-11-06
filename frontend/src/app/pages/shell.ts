import { Component, inject, signal, OnInit, DestroyRef, HostListener } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { auditTime, fromEvent, interval, merge } from 'rxjs';
import { LiveDataService } from '../shared/live-data.service';
import { CommonModule } from '@angular/common';
import { RouterOutlet, RouterLink, RouterLinkActive, Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import {ApiService} from '../shared/api.service';
import {NotificationsService, GymNotification} from '../core/notifications.service';
import { AccessibilityTrigger } from '../shared/accessibility-trigger';
@Component({ standalone: true, imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive, AccessibilityTrigger], templateUrl: './shell.html' })
export class Shell implements OnInit {
    auth = inject(AuthService);
    readonly alerts = inject(NotificationsService);
    notificationsOpen = signal(false);
    @HostListener('document:keydown.escape') closeAlertsOnEscape(){this.notificationsOpen.set(false);}
    openAlert(n: GymNotification){
      if(!/^\/sistema\/[a-z0-9-]+(?:\?[a-z0-9=&_-]+)?$/i.test(n.ruta))return;
      this.notificationsOpen.set(false);
      this.alerts.markRead(n.id).subscribe({next:()=>this.alerts.refresh(),error:()=>this.alerts.refresh()});
      void this.router.navigateByUrl(n.ruta);
    }

    private router = inject(Router);
    private api = inject(ApiService);
    menu = signal(false);
    private live = inject(LiveDataService);
    private destroyRef = inject(DestroyRef);
    private currentPage: unknown = null;
    private lastSync = 0;
    activatePage(page: unknown) { this.currentPage = page; this.lastSync = Date.now(); }
    deactivatePage(page: unknown) { if (this.currentPage === page) this.currentPage = null; }
    private syncCurrentPage(): void {
      if (document.hidden || !navigator.onLine || !this.currentPage) return;
      // No reemplazar formularios, menús desplegados ni el contexto del usuario al editar.
      if (document.querySelector('.workspace .modal-backdrop')) return;
      const focused = document.activeElement;
      if (focused instanceof HTMLInputElement || focused instanceof HTMLTextAreaElement ||
          focused instanceof HTMLSelectElement || focused?.getAttribute('contenteditable') === 'true') return;
      if (Date.now() - this.lastSync < 2500) return;
      const page = this.currentPage as { sync?: () => void; reload?: () => void; load?: () => void };
      const action = page.sync ?? page.reload ?? page.load;
      if (typeof action === 'function') {
        this.lastSync = Date.now();
        action.call(page);
      }
    }

    ngOnInit() {
      this.alerts.refresh();
      merge(interval(30000),fromEvent(window,'focus'),fromEvent(document,'visibilitychange'))
       .pipe(auditTime(300),takeUntilDestroyed(this.destroyRef))
       .subscribe(()=>{if(!document.hidden)this.alerts.refresh();});
      this.auth.refresh().subscribe({ error: () => this.auth.logout() });
      if (this.auth.role() === 'CLIENTE') {
        this.api.membership().subscribe({ next:r => this.auth.membershipLevel.set(r.membresia?.nivelContratado || null) });
      }
      // Datos recientes cada 15 segundos, al volver a la pestaña y después de escribir.
      // Las suscripciones desaparecen automáticamente al salir del workspace.
      merge(interval(15000), fromEvent(window, 'focus'), fromEvent(window, 'online'),
            fromEvent(document, 'visibilitychange'), this.live.changed)
        .pipe(auditTime(450), takeUntilDestroyed(this.destroyRef))
        .subscribe(() => this.syncCurrentPage());
    }
    get isPremium(){return this.auth.membershipLevel()==='PREMIUM';}
    get hasCoach(){const n=this.auth.membershipLevel();return n==='PLUS'||n==='PREMIUM'||n==='LEGACY';}
    logout() { this.auth.logout(); }
    closeMenu() { this.menu.set(false); this.notificationsOpen.set(false); }
    get currentTitle() { const path = this.router.url.split("?")[0].split("/").pop(); const pages: Record<string, string> = { panel: "Resumen", planes: "Planes", usuarios: "Usuarios", caja: "Caja y pagos", negocio: "Datos del gimnasio", perfil: "Mi perfil", notificaciones: "Notificaciones", alimentacion:"Alimentación", premium: "Evaluaciones", terminales: "Terminales", asignaciones: "Asignaciones", asistencias: "Asistencias", alumnos: "Mis alumnos", rutinas: "Rutinas", progreso: "Mi progreso" }; return pages[path || ""] || "Panel"; }
    get roleLabel() { return this.auth.role() === 'ADMIN' ? 'Administración' : this.auth.role() === 'ENTRENADOR' ? 'Entrenador' : 'Miembro'; }
}
