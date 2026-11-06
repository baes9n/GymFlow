import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Page } from './models';
import { catchError, finalize, forkJoin, of, timeout } from 'rxjs';

export type NotificationKind = 'RUTINAS' | 'ALIMENTACION' | 'PAGOS' | 'MEMBRESIAS' | 'ENTRENADORES' | 'CITAS';
export interface GymNotification {
  id: number; tipo: NotificationKind; titulo: string; mensaje: string; ruta: string;
  creadoEn: string; leidaEn: string | null; emailEstado: string;
}
export interface NotificationPreferences {
  correoActivo: boolean; rutinas: boolean; alimentacion: boolean; pagos: boolean;
  membresias: boolean; entrenadores: boolean; citas:boolean;
}
@Injectable({providedIn:'root'})
export class NotificationsService {
  private http=inject(HttpClient);
  readonly unread=signal(0);
  readonly recent=signal<GymNotification[]>([]);
  readonly loading=signal(false);
  private refreshInProgress = false;
  /** Una sola sincronización en vuelo, con tiempo máximo y errores independientes. */
  refresh(): void {
    if (this.refreshInProgress) return;
    this.refreshInProgress = true;
    this.loading.set(true);
    forkJoin({
      count: this.http.get<{ sinLeer: number }>('/api/notificaciones/contador').pipe(
        timeout({ first: 10000 }), catchError(() => of(null)),
      ),
      latest: this.http.get<Page<GymNotification>>('/api/notificaciones', {
        params: { pagina: 0, tamano: 5 },
      }).pipe(timeout({ first: 10000 }), catchError(() => of(null))),
    }).pipe(finalize(() => {
      this.refreshInProgress = false;
      this.loading.set(false);
    })).subscribe(({ count, latest }) => {
      if (count !== null) this.unread.set(count.sinLeer ?? 0);
      if (latest !== null) this.recent.set(latest.content ?? []);
    });
  }
  list(page=0,filter='',onlyUnread=false){
    let params=new HttpParams().set('pagina',page).set('tamano',15).set('noLeidas',onlyUnread);
    if(filter)params=params.set('tipo',filter);
    return this.http.get<Page<GymNotification>>('/api/notificaciones',{params});
  }
  markRead(id:number){return this.http.patch<GymNotification>(`/api/notificaciones/${id}/leer`,{});}
  markAll(){return this.http.patch<{actualizadas:number}>('/api/notificaciones/leer-todas',{});}
  remove(id:number){return this.http.delete<void>(`/api/notificaciones/${id}`);}
  preferences(){return this.http.get<NotificationPreferences>('/api/notificaciones/preferencias');}
  savePreferences(value:NotificationPreferences){return this.http.put<NotificationPreferences>('/api/notificaciones/preferencias',value);}
}
