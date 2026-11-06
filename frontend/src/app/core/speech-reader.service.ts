import { Injectable, NgZone, OnDestroy, inject, signal } from '@angular/core';
import { NavigationStart, Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { AccessibilityService } from './accessibility.service';

/** Lectura contextual y voluntaria. Nunca consulta la API ni lee valores de formularios. */
@Injectable({ providedIn: 'root' })
export class SpeechReaderService implements OnDestroy {
  readonly supported = typeof window !== 'undefined' && 'speechSynthesis' in window && 'SpeechSynthesisUtterance' in window;
  readonly speaking = signal(false);
  readonly message = signal('');
  private readonly options = inject(AccessibilityService);
  private readonly zone = inject(NgZone);
  private readonly router = inject(Router);
  private readonly navigation: Subscription;
  private pending: ReturnType<typeof setTimeout> | null = null;
  private candidate: Element | null = null;
  private lastText = '';
  private lastAt = 0;
  private active = false;
  private readonly dateFormatter = new Intl.DateTimeFormat('es-EC', { day: 'numeric', month: 'long', year: 'numeric' });
  private readonly blocked = '.gf-accessibility-ui, input, textarea, select, [contenteditable], [aria-hidden="true"], [data-speech-ignore], .password-row, pre, code, kbd, .terminal-secret, .qr-image-wrap, .gf-client-qr-image, .gf-client-qr-placeholder, #printable-receipt';
  private readonly semanticCard = '[data-speech-summary], .gf-ops-kpi, .gf-client-metric, .gf-coach-kpi, .stat-card, .gf-notif-entry, .gf-notif-compact .gf-notif-entry, .gf-ops-warning, .gf-ops-ok, .gf-revenue-split>div, .gf-tier-row, .gf-client-feature-panel, .gf-food-client-item, .gf-coach-routine-item, .student-item';
  private readonly readable = 'h1,h2,h3,h4,h5,h6,p,li,summary,label,button,a,th,td,[role="button"],[role="tab"],.gf-notif-title';

  constructor() {
    this.navigation = this.router.events.subscribe(event => { if (event instanceof NavigationStart) this.stop(); });
    this.zone.runOutsideAngular(() => {
      document.addEventListener('pointerover', this.onPointerOver, { passive: true });
      document.addEventListener('pointerout', this.onPointerOut, { passive: true });
      document.addEventListener('focusin', this.onFocusIn, { passive: true });
      document.addEventListener('visibilitychange', this.onVisibilityChange, { passive: true });
    });
  }

  initialize(): void {
    this.active = this.supported && this.options.settings().speechOnHover;
    if (!this.supported && this.options.settings().speechOnHover) {
      this.options.update('speechOnHover', false);
      this.message.set('La lectura no está disponible en este navegador.');
    }
  }

  enable(): void {
    if (!this.supported) {
      this.message.set('No se encontró una voz compatible en el navegador.');
      return;
    }
    this.active = true;
    this.options.update('speechOnHover', true);
    this.message.set('Activada. Mantén el cursor sobre una tarjeta o texto para escucharlo.');
    this.speak('Lectura por voz activada.', true);
  }

  disable(): void {
    this.active = false;
    this.options.update('speechOnHover', false);
    this.stop();
    this.message.set('Lectura desactivada.');
  }

  stop(): void {
    if (this.pending !== null) clearTimeout(this.pending);
    this.pending = null;
    this.candidate = null;
    if (this.supported) window.speechSynthesis.cancel();
    this.zone.run(() => this.speaking.set(false));
  }

  /** Prueba accesible sin necesidad de apuntar a los controles del panel. */
  example(): void {
    if (!this.supported) return;
    this.speak('GymFlow. Tienes una rutina nueva. Revisa sus ejercicios y objetivos.', true);
  }

  private readonly onVisibilityChange = (): void => { if (document.hidden) this.stop(); };

  private readonly onPointerOver = (event: PointerEvent): void => {
    if (!this.active || event.pointerType === 'touch' || !window.matchMedia('(pointer: fine)').matches) return;
    const next = this.findReadable(event.target);
    if (next === this.candidate) return;
    this.cancelPending();
    this.candidate = next;
    if (next) this.pending = setTimeout(() => {
      this.pending = null;
      if (this.candidate === next) this.read(next);
    }, 850);
  };

  private readonly onPointerOut = (event: PointerEvent): void => {
    if (!this.candidate) return;
    const related = event.relatedTarget;
    if (related instanceof Node && this.candidate.contains(related)) return;
    if (event.target instanceof Node && this.candidate.contains(event.target)) {
      this.cancelPending();
      this.candidate = null;
    }
  };

  private readonly onFocusIn = (event: FocusEvent): void => {
    if (!this.active) return;
    const next = this.findReadable(event.target);
    this.cancelPending();
    this.candidate = next;
    if (next) this.pending = setTimeout(() => {
      this.pending = null;
      if (this.candidate === next) this.read(next);
    }, 350);
  };

  private cancelPending(): void {
    if (this.pending !== null) clearTimeout(this.pending);
    this.pending = null;
  }

  private findReadable(target: EventTarget | null): Element | null {
    if (!(target instanceof Element) || target.closest(this.blocked)) return null;
    const card = target.closest(this.semanticCard);
    const element = card ?? target.closest(this.readable);
    if (!element || !element.closest('#gf-application') || !element.getClientRects().length || element.closest(this.blocked)) return null;
    // Don't read entire large panels or interactive forms; limit to one semantic unit.
    if (element.matches('label') && element.querySelector('input,select,textarea')) return null;
    return element;
  }

  private read(element: Element): void {
    if (!this.active || document.hidden) return;
    const raw = this.getContent(element);
    const text = this.prepareForSpeech(raw);
    if (!text || text.length < 3 || text === this.lastText && Date.now() - this.lastAt < 7000) return;
    this.lastText = text;
    this.lastAt = Date.now();
    this.speak(text);
  }

  private getContent(element: Element): string {
    if (element.matches('.gf-notif-entry')) {
      const title = element.querySelector('.gf-notif-title')?.textContent?.trim() || '';
      const detail = element.querySelector('.gf-notif-body p')?.textContent?.trim() || '';
      const date = element.querySelector('.gf-notif-timestamp')?.textContent?.trim()
        || element.querySelector('.gf-notif-meta')?.textContent?.trim() || '';
      return [title, detail, date].filter(Boolean).join('. ');
    }
    if (element.matches('.gf-tier-row')) {
      const category = element.querySelector('span')?.textContent?.trim() || '';
      const count = element.querySelector('strong')?.textContent?.trim() || '';
      return `Clientes con membresía ${category}: ${count}`;
    }
    const description = element.getAttribute('data-speech-summary');
    if (description) return description;
    const label = element.getAttribute('aria-label');
    if (label) return label;
    // For a table cell, include its column name; don't pronounce isolated amounts without context.
    if (element.matches('td')) {
      const cell = element as HTMLTableCellElement;
      const table = cell.closest('table');
      const header = table?.querySelectorAll('thead th').item(cell.cellIndex)?.textContent?.trim();
      return `${header ? header + ': ' : ''}${cell.innerText}`;
    }
    // Preserve line boundaries so numbers get spoken with their label, not in one run-on string.
    const text = (element as HTMLElement).innerText || element.textContent || '';
    return text.replace(/\s*\n\s*/g, '. ');
  }

  /** Human-readable units, dates and actions. Suppresses technical strings and unsafe text. */
  private prepareForSpeech(raw: string): string {
    if (/(?:Bearer\s+\S+|eyJ[A-Za-z0-9_-]{15,}|JWT_SECRET|refresh_token|client_secret|https?:\/\/|localhost:\d+|\/api\/|[A-Fa-f0-9]{32,})/i.test(raw)) return '';
    let text = raw
      .replace(/[↗↖↘↙➜→←▣◈◉✓✔✕✖▸▶▲▼]/g, ' ')
      .replace(/\s*\(\s*\)/g, '')
      .replace(/\bQR\b/gi, 'código QR')
      .replace(/\bOct\b/g, 'octubre').replace(/\bSep\b/g, 'septiembre')
      .replace(/\bNov\b/g, 'noviembre').replace(/\bDec\b/g, 'diciembre')
      .replace(/\bID\b/g, 'identificador')
      .replace(/\bUSD\b/g, 'dólares')
      .replace(/\b([0-9]{1,2})\/([0-9]{1,2})\/([0-9]{4})\b/g, (_, day: string, month: string, year: string) => {
        const d = new Date(Number(year), Number(month) - 1, Number(day));
        return d.getDate() === Number(day) && d.getMonth() === Number(month) - 1
          ? this.dateFormatter.format(d) : `${day} del ${month} del ${year}`;
      })
      .replace(/\$\s*(\d+(?:[.,]\d{3})*)(?:[.,](\d{2}))?/g, (_whole: string, integral: string, cents: string | undefined) => {
        const number = integral.replace(/[.,]/g, '');
        const cent = Number(cents || '00');
        return `${number} ${Number(number) === 1 ? 'dólar' : 'dólares'}${cent ? ` con ${cent} centavos` : ''}`;
      })
      .replace(/\b(\d{1,2}):(\d{2})\b/g, (_whole, hours: string, minutes: string) => `${Number(hours)} horas y ${Number(minutes)} minutos`)
      .replace(/\b(\d+)\s*%/g, '$1 por ciento')
      .replace(/\s*\.\s*(?:\.\s*)+/g, '. ')
      .replace(/\s+/g, ' ').trim();
    // Read meaningful short units, not whole screens or long autogenerated text.
    if (text.length > 390) {
      const cut = text.slice(0, 390);
      const stop = Math.max(cut.lastIndexOf('. '), cut.lastIndexOf('; '));
      text = (stop > 160 ? cut.slice(0, stop + 1) : cut).trim();
    }
    // Avoid isolated symbols, technical identifiers and passwords exposed as text.
    if (!/[\p{L}]/u.test(text) || /^(?:[a-z0-9_-]{28,}|\S+@\S+\.\S+)$/i.test(text)) return '';
    return /[.!?]$/.test(text) ? text : `${text}.`;
  }

  private speak(text: string, isConfirmation = false): void {
    if (!this.supported || (!this.active && !isConfirmation)) return;
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.lang = 'es-EC';
    utterance.rate = this.options.settings().speechRate;
    utterance.volume = 1;
    const voices = window.speechSynthesis.getVoices();
    const spanish = voices.find(voice => voice.lang.toLowerCase().startsWith('es') && voice.localService)
      ?? voices.find(voice => voice.lang.toLowerCase().startsWith('es'));
    if (spanish) { utterance.voice = spanish; utterance.lang = spanish.lang; }
    utterance.onstart = () => this.zone.run(() => this.speaking.set(true));
    utterance.onend = () => this.zone.run(() => this.speaking.set(false));
    utterance.onerror = event => this.zone.run(() => {
      this.speaking.set(false);
      if (event.error !== 'canceled' && event.error !== 'interrupted') {
        this.message.set('No se pudo reproducir la voz. Revisa las voces en español del navegador.');
      }
    });
    window.speechSynthesis.speak(utterance);
  }

  ngOnDestroy(): void {
    this.stop();
    this.navigation.unsubscribe();
    document.removeEventListener('pointerover', this.onPointerOver);
    document.removeEventListener('pointerout', this.onPointerOut);
    document.removeEventListener('focusin', this.onFocusIn);
    document.removeEventListener('visibilitychange', this.onVisibilityChange);
  }
}
