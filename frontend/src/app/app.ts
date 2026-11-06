import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AccessibilityService } from './core/accessibility.service';
import { AccessibilityPanel } from './shared/accessibility-panel';

@Component({
  selector: 'gf-root',
  standalone: true,
  imports: [RouterOutlet, AccessibilityPanel],
  template: `<div id="gf-application" [attr.inert]="accessibility.open() ? '' : null"
    [attr.aria-hidden]="accessibility.open() ? 'true' : null"><router-outlet /></div>
    <gf-accessibility-panel />`
})
export class App {
  readonly accessibility = inject(AccessibilityService);
}
