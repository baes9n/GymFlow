import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, HostListener, NgZone, OnDestroy, inject } from '@angular/core';
import { AccessibilityService, AccessibilitySettings, UiScale, UiSpacing } from '../core/accessibility.service';
import { ModalFocus } from './modal-focus';
import { SpeechReaderService } from '../core/speech-reader.service';

@Component({
  selector: 'gf-accessibility-panel',
  standalone: true,
  imports: [CommonModule, ModalFocus],
  templateUrl: './accessibility-panel.html'
})
export class AccessibilityPanel implements AfterViewInit, OnDestroy {
  readonly accessibility = inject(AccessibilityService);
  private readonly zone = inject(NgZone);
  readonly speech = inject(SpeechReaderService);
  readonly sizeOptions: ReadonlyArray<UiScale> = [90, 100, 110, 125, 150];
  readonly spacingOptions: ReadonlyArray<{ value: UiSpacing; label: string }> = [
    { value: 'normal', label: 'Normal' },
    { value: 'amplio', label: 'Cómodo' },
    { value: 'maximo', label: 'Amplio' }
  ];

  private pointerHandler = (event: PointerEvent): void => {
    if (!this.accessibility.settings().readingGuide) return;
    if (event.pointerType === 'touch') return;
    if (event.target instanceof Element && event.target.closest('.gf-accessibility-ui')) return;
    document.documentElement.style.setProperty('--gf-a11y-guide-y', `${Math.round(event.clientY)}px`);
  };

  ngAfterViewInit(): void {
    this.speech.initialize();
    this.zone.runOutsideAngular(() => document.addEventListener('pointermove', this.pointerHandler, { passive: true }));
  }

  ngOnDestroy(): void {
    document.removeEventListener('pointermove', this.pointerHandler);
  }

  set<K extends keyof AccessibilitySettings>(key: K, value: AccessibilitySettings[K]): void {
    this.accessibility.update(key, value);
  }

  toggle(key: 'highContrast' | 'readableFont' | 'underlineLinks' | 'strongFocus' | 'reduceMotion' | 'largeTargets' | 'largeCursor' | 'readingGuide' | 'hideDecorativeImages'): void {
    this.set(key, !this.accessibility.settings()[key]);
  }

  close(): void { this.accessibility.open.set(false); }
  open(): void { this.accessibility.open.set(true); }
  reset(): void { this.speech.disable(); this.accessibility.reset(); }
  toggleSpeech(): void { this.accessibility.settings().speechOnHover ? this.speech.disable() : this.speech.enable(); }
  setSpeechRate(value: number): void { this.set('speechRate', value); this.speech.stop(); }

  @HostListener('document:keydown', ['$event'])
  keyboardShortcuts(event: Event): void {
    const keyEvent = event as KeyboardEvent;
    if (keyEvent.altKey && keyEvent.shiftKey && keyEvent.key.toLowerCase() === 'a') {
      keyEvent.preventDefault();
      this.accessibility.open() ? this.close() : this.open();
      return;
    }
    if (keyEvent.key === 'Escape' && this.accessibility.open()) {
      keyEvent.preventDefault();
      this.close();
    }
  }

  jumpToContent(): void {
    this.close();
    queueMicrotask(() => {
      const main = document.querySelector<HTMLElement>('#gf-application main, #gf-application [role="main"]');
      if (!main) return;
      if (!main.hasAttribute('tabindex')) main.setAttribute('tabindex', '-1');
      main.focus({ preventScroll: true });
      main.scrollIntoView({ block: 'start', behavior: 'auto' });
    });
  }
}
