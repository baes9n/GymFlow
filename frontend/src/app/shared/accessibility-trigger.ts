import { Component, Input, inject } from '@angular/core';
import { AccessibilityService } from '../core/accessibility.service';

/** Acceso integrado en navegación y encabezados; nunca se superpone al contenido. */
@Component({
  selector: 'gf-accessibility-trigger',
  standalone: true,
  template: `<button type="button" class="gf-a11y-inline-trigger" [class.gf-a11y-inline-trigger--icon]="iconOnly"
    [attr.aria-expanded]="accessibility.open()" aria-haspopup="dialog" aria-controls="gf-accessibility-dialog"
    aria-label="Abrir ajustes de accesibilidad" title="Accesibilidad (Alt + Mayús + A)" (click)="accessibility.open.set(true)">
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" aria-hidden="true" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="4" r="2"/><path d="m4 8 8 2 8-2M12 10v10m0-6-5 7m5-7 5 7"/></svg>
    @if (!iconOnly) { <span>Accesibilidad</span> }
  </button>`
})
export class AccessibilityTrigger {
  @Input() iconOnly = false;
  readonly accessibility = inject(AccessibilityService);
}
