import { AfterViewInit, Directive, ElementRef, HostListener, OnDestroy, inject } from '@angular/core';

/** Focus stays within the active dialog; focus is restored after closing. */
@Directive({ selector: '[gfModalFocus]', standalone: true })
export class ModalFocus implements AfterViewInit, OnDestroy {
  private readonly element: ElementRef<HTMLElement> = inject(ElementRef);
  private previousFocus: HTMLElement | null = null;
  private readonly selectors = 'button:not(:disabled),a[href],input:not(:disabled),textarea:not(:disabled),select:not(:disabled),[tabindex]:not([tabindex="-1"]):not([disabled])';

  ngAfterViewInit(): void {
    this.previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    queueMicrotask(() => {
      const dialog = this.element.nativeElement;
      if (!dialog.isConnected || dialog.contains(document.activeElement)) return;
      const target = dialog.querySelector<HTMLElement>('input[autofocus],input:not([type="hidden"]):not(:disabled),[role="combobox"],button:not(:disabled)');
      (target ?? dialog).focus({ preventScroll: true });
    });
  }

  ngOnDestroy(): void {
    if (this.previousFocus?.isConnected) this.previousFocus.focus({ preventScroll: true });
  }

  @HostListener('keydown', ['$event'])
  onKeydown(event: KeyboardEvent): void {
    if (event.key !== 'Tab') return;
    const items = Array.from(this.element.nativeElement.querySelectorAll<HTMLElement>(this.selectors))
      .filter(el => el.getClientRects().length > 0 && getComputedStyle(el).visibility !== 'hidden');
    if (!items.length) { event.preventDefault(); this.element.nativeElement.focus(); return; }
    const first = items[0], last = items[items.length - 1];
    if (event.shiftKey && (document.activeElement === first || !this.element.nativeElement.contains(document.activeElement))) {
      event.preventDefault(); last.focus();
    } else if (!event.shiftKey && (document.activeElement === last || !this.element.nativeElement.contains(document.activeElement))) {
      event.preventDefault(); first.focus();
    }
  }
}
