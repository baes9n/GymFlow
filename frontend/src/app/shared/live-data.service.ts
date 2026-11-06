import { Injectable } from '@angular/core';
import { Subject } from 'rxjs';

/** Señal de invalidación local después de una operación que cambia datos. */
@Injectable({ providedIn: 'root' })
export class LiveDataService {
  readonly changed = new Subject<void>();
  notifyChanged(): void { this.changed.next(); }
}
