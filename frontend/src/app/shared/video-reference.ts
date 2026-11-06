import { ModalFocus } from './modal-focus';
import { Component, Input, HostListener, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
@Component({
  selector:'gf-video-reference',standalone:true,imports:[CommonModule,ModalFocus],
  template:`
    <button *ngIf="embed" type="button" class="btn btn-soft btn-small" (click)="open=true" [attr.aria-label]="'Ver video del ejercicio '+name">▶ Ver técnica</button>
    <div class="modal-backdrop" *ngIf="open" (click)="open=false">
      <section gfModalFocus tabindex="-1" class="modal wide gf-video-dialog" role="dialog" aria-modal="true" aria-label="Video del ejercicio" (click)="$event.stopPropagation()">
        <div class="modal-top"><h2>{{name}}</h2><button type="button" class="modal-close" aria-label="Cerrar video" (click)="open=false">×</button></div>
        <div class="gf-video-frame"><iframe *ngIf="open && embed" [src]="embed" title="Referencia del ejercicio" allow="accelerometer; encrypted-media; gyroscope; picture-in-picture" allowfullscreen referrerpolicy="strict-origin-when-cross-origin"></iframe></div>
        <p class="helper-text">Video de referencia añadido por el entrenador. Sigue sus instrucciones para tu caso.</p>
      </section>
    </div>`
})
export class VideoReference {
  @Input() name='Ejercicio';
  private sanitizer=inject(DomSanitizer);
  embed:SafeResourceUrl|null=null;
  open=false;
  @Input() set url(raw:string|null|undefined) {
    const match=(raw||'').match(/^https:\/\/(?:www\.)?youtube\.com\/watch\?v=([\w-]{11})$/);
    this.embed=match ? this.sanitizer.bypassSecurityTrustResourceUrl('https://www.youtube-nocookie.com/embed/'+match[1]+'?rel=0') : null;
    if(!this.embed)this.open=false;
  }
  @HostListener('document:keydown.escape') onEscape(){this.open=false;}
}
