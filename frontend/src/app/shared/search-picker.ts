import {
  Component, ElementRef, EventEmitter, HostListener, Input, OnChanges, OnDestroy, OnInit,
  Output, SimpleChanges, ViewChild, inject
} from '@angular/core';
import { CommonModule, DOCUMENT } from '@angular/common';

/** Normalized option for a searchable, single-field entity selector. */
export interface SearchOption {
  id: number;
  label: string;
  detail?: string;
}

function normalize(value: string): string {
  return value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('es').trim();
}

@Component({
  selector: 'gf-search-picker',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="search-picker" [class.search-picker-disabled]="disabled">
      <div class="search-picker-control">
        <input
          type="search"
          class="search-picker-input"
          [id]="inputId"
          [value]="query"
          [placeholder]="placeholder"
          [disabled]="disabled"
          [attr.aria-label]="ariaLabel"
          role="combobox"
          aria-autocomplete="list"
          [attr.aria-expanded]="expanded"
          [attr.aria-controls]="inputId + '-options'"
          [attr.aria-activedescendant]="expanded && activeIndex >= 0 ? inputId + '-option-' + activeIndex : null"
          autocomplete="off"
          (focus)="onFocus()"
          (input)="onInput($event)"
          (keydown)="onKeydown($event)"
        />
        <button *ngIf="value && !disabled" type="button" class="search-picker-clear"
          aria-label="Borrar selección" title="Borrar selección" (click)="clear()">×</button>
        <span *ngIf="!value" class="search-picker-icon" aria-hidden="true">⌕</span>
      </div>
      <div *ngIf="expanded" #results popover="manual" class="search-picker-list" [ngStyle]="overlayStyle" [id]="inputId + '-options'" role="listbox" [attr.aria-label]="ariaLabel">
        <button *ngFor="let option of suggestions; let i=index; trackBy: trackOption" type="button"
          role="option" class="search-picker-option" [id]="inputId + '-option-' + i"
          [class.search-picker-option-active]="i===activeIndex"
          [attr.aria-selected]="i===activeIndex" (mouseenter)="activeIndex=i"
          (click)="choose(option)">
          <span class="search-picker-result"><strong>{{option.label}}</strong><small *ngIf="option.detail">{{option.detail}}</small></span>
          <span class="search-picker-check" aria-hidden="true">↵</span>
        </button>
        <div *ngIf="!suggestions.length" class="search-picker-empty" role="status">
          Sin coincidencias. Prueba con otro nombre o correo.
        </div>
        <div *ngIf="suggestions.length && matchingCount > suggestions.length" class="search-picker-hint">
          {{matchingCount - suggestions.length}} coincidencias más · Escribe para afinar la búsqueda
        </div>
      </div>
      <span class="sr-only" aria-live="polite">{{expanded ? matchingCount + ' resultados disponibles' : ''}}</span>
    </div>
  `
})
export class SearchPicker implements OnChanges, OnInit, OnDestroy {
  private readonly host: ElementRef<HTMLElement> = inject<ElementRef<HTMLElement>>(ElementRef);
  private document = inject(DOCUMENT);
  private popupElement: HTMLElement | null = null;
  private readonly onCapturedScroll = () => {
    if (this.expanded) this.positionOverlay();
  };

  /** The native popover top layer escapes clipping and transformed dialogs. */
  @ViewChild('results') set resultsRef(ref: ElementRef<HTMLElement> | undefined) {
    if (!ref) {
      this.popupElement = null;
      return;
    }
    const popup = ref.nativeElement;
    this.popupElement = popup;
    // The view may not be connected until the current Angular render completes.
    queueMicrotask(() => {
      if (this.popupElement !== popup || !popup.isConnected || !this.expanded) return;
      // The browser's top layer escapes overflow:auto and dialog transforms.
      if (!popup.matches(':popover-open')) popup.showPopover();
      Object.assign(popup.style, this.overlayStyle);
      this.host.nativeElement.querySelector<HTMLInputElement>('input')?.focus({ preventScroll: true });
    });
  }

  ngOnInit(): void {
    // Modal scrolling does not bubble to window, so listen in the capture phase.
    this.document.addEventListener('scroll', this.onCapturedScroll, true);
  }

  ngOnDestroy(): void {
    this.document.removeEventListener('scroll', this.onCapturedScroll, true);
    if (this.popupElement?.matches(':popover-open')) this.popupElement.hidePopover();
  }
  @Input() inputId = 'search-picker';
  @Input() ariaLabel = 'Buscar y seleccionar';
  @Input() placeholder = 'Escribe un nombre para buscar…';
  @Input() options: SearchOption[] = [];
  @Input() value: number | null = 0;
  @Input() disabled = false;
  @Input() limit = 7;
  @Output() valueChange = new EventEmitter<number>();

  query = '';
  expanded = false;
  activeIndex = -1;
  overlayStyle: Record<string, string> = {};
  private typing = false;

  ngOnChanges(changes: SimpleChanges): void {
    // Keep a selected label synchronized when options arrive asynchronously.
    // Do not overwrite the query while the user is typing a replacement.
    if (!this.typing && (changes['value'] || changes['options'])) {
      this.restoreLabel();
    }
  }

  get matching(): SearchOption[] {
    const q = normalize(this.query);
    if (!q || !this.typing) return [];
    const matches = this.options.filter(o =>
      normalize(o.label).includes(q) || normalize(o.detail || '').includes(q)
    );
    return matches.sort((a, b) => {
      const ap = normalize(a.label).startsWith(q) ? 0 : 1;
      const bp = normalize(b.label).startsWith(q) ? 0 : 1;
      return ap - bp || a.label.localeCompare(b.label, 'es');
    });
  }
  get matchingCount(): number { return this.matching.length; }
  get suggestions(): SearchOption[] { return this.matching.slice(0, Math.max(1, this.limit)); }
  trackOption(_i: number, option: SearchOption) { return option.id; }

  onFocus(): void {
    // Avoid dumping hundreds of results merely by focusing an empty field.
    this.expanded = this.typing && !!this.query.trim();
    if (this.expanded) this.positionOverlay();
  }
  onInput(event: Event): void {
    this.query = (event.target as HTMLInputElement).value;
    this.typing = true;
    this.expanded = !!this.query.trim();
    this.activeIndex = this.suggestions.length ? 0 : -1;
    if (this.expanded) this.positionOverlay();
    if (this.value) this.valueChange.emit(0);
  }
  onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      this.closeAndRestore();
      event.stopPropagation();
      return;
    }
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      if (!this.query.trim()) return;
      this.typing = true;
      this.expanded = true;
      this.positionOverlay();
      if (!this.suggestions.length) return;
      this.activeIndex = (this.activeIndex + (event.key === 'ArrowDown' ? 1 : -1) + this.suggestions.length) % this.suggestions.length;
      requestAnimationFrame(() => this.scrollActiveIntoView());
    }
    if (event.key === 'Enter' && this.expanded && this.activeIndex >= 0) {
      event.preventDefault();
      const item = this.suggestions[this.activeIndex];
      if (item) this.choose(item);
    }
    if (event.key === 'Tab') this.closeAndRestore();
  }
  choose(option: SearchOption): void {
    this.value = option.id;
    this.query = option.label;
    this.typing = false;
    this.expanded = false;
    this.activeIndex = -1;
    this.valueChange.emit(option.id);
    this.host.nativeElement.querySelector<HTMLInputElement>('input')?.focus({ preventScroll: true });
  }
  clear(): void {
    this.value = 0;
    this.query = '';
    this.typing = false;
    this.expanded = false;
    this.activeIndex = -1;
    this.valueChange.emit(0);
    this.host.nativeElement.querySelector('input')?.focus();
  }
  private restoreLabel(): void {
    this.query = this.options.find(o => o.id === Number(this.value))?.label || '';
  }
  private closeAndRestore(): void {
    this.expanded = false;
    this.typing = false;
    this.activeIndex = -1;
    this.restoreLabel();
  }
  private scrollActiveIntoView(): void {
    const list = this.popupElement;
    if (!list || this.activeIndex < 0) return;
    const option = list.querySelector<HTMLElement>('.search-picker-option-active');
    if (!option) return;
    const top = option.offsetTop;
    if (top < list.scrollTop) list.scrollTop = top;
    else if (top + option.offsetHeight > list.scrollTop + list.clientHeight) {
      list.scrollTop = top + option.offsetHeight - list.clientHeight;
    }
  }

  private insidePicker(target: Node | null): boolean {
    return !!target && (this.host.nativeElement.contains(target) || !!this.popupElement?.contains(target));
  }

  private positionOverlay(): void {
    const input = this.host.nativeElement.querySelector<HTMLInputElement>('input');
    if (!input) return;
    const box = input.getBoundingClientRect();
    const gap = 6;
    const pad = 10;

    // Account for the usable dialog area, not only the browser viewport.
    const dialog = input.closest<HTMLElement>('.modal');
    const dialogRect = dialog?.getBoundingClientRect();
    const footer = dialog?.querySelector<HTMLElement>('.modal-footer');
    const footerRect = footer?.getBoundingClientRect();
    const topBoundary = Math.max(pad, (dialogRect?.top ?? pad) + (dialog ? pad : 0));
    const bottomBoundary = Math.min(
      window.innerHeight - pad,
      (dialogRect?.bottom ?? window.innerHeight) - (dialog ? pad : 0),
      footerRect ? footerRect.top - gap : window.innerHeight
    );
    const below = Math.max(0, bottomBoundary - box.bottom - gap);
    const above = Math.max(0, box.top - topBoundary - gap);
    const desired = Math.min(252, this.suggestions.length * 49 + (this.matchingCount > this.suggestions.length ? 38 : 16));
    const useAbove = below < Math.min(desired, 190) && above > below;
    const available = useAbove ? above : below;
    const maxHeight = Math.max(64, Math.min(252, available));
    const width = Math.min(box.width, window.innerWidth - pad * 2);
    const left = Math.max(pad, Math.min(box.left, window.innerWidth - width - pad));

    this.overlayStyle = {
      left: `${left}px`,
      width: `${width}px`,
      maxHeight: `${maxHeight}px`,
      ...(useAbove
        ? { bottom: `${window.innerHeight - box.top + gap}px`, top: 'auto' }
        : { top: `${box.bottom + gap}px`, bottom: 'auto' })
    };
    // Scroll events may be raised outside Angular change detection.
    if (this.popupElement) Object.assign(this.popupElement.style, this.overlayStyle);
  }

  @HostListener('window:resize')
  @HostListener('window:scroll')
  reposition(): void { if (this.expanded) this.positionOverlay(); }

  @HostListener('document:pointerdown', ['$event'])
  outside(event: PointerEvent): void {
    if (!this.insidePicker(event.target as Node)) this.closeAndRestore();
  }

  @HostListener('focusout', ['$event'])
  leave(event: FocusEvent): void {
    const next = event.relatedTarget as Node | null;
    if (next && !this.insidePicker(next)) this.closeAndRestore();
  }
}