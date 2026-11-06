import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService } from '../shared/api.service';
import { Plan } from '../core/models';
import { AccessibilityTrigger } from '../shared/accessibility-trigger';

@Component({
  standalone: true,
  imports: [CommonModule, RouterLink, AccessibilityTrigger],
  templateUrl: './landing.html',
  styleUrl: './landing.css'
})
export class Landing implements OnInit {
  private readonly api = inject(ApiService);
  readonly plans = signal<Plan[]>([]);
  readonly loading = signal(true);
  readonly menuOpen = signal(false);
  readonly year = new Date().getFullYear();

  ngOnInit(): void {
    this.api.publicPlans().subscribe({
      next: (response) => {
        this.plans.set(response.content.filter((plan) => plan.activo));
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  trackPlan(_index: number, plan: Plan): number { return plan.id; }
  toggleMenu(): void { this.menuOpen.update((open) => !open); }
  closeMenu(): void { this.menuOpen.set(false); }

  /** Desplaza a una sección sin navegar ni reconstruir el componente Angular. */
  goToSection(event: MouseEvent, sectionId: string): void {
    // Mantiene el comportamiento natural del enlace al abrir otra pestaña.
    if (event.defaultPrevented || event.button !== 0 ||
        event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) {
      return;
    }

    const target = document.getElementById(sectionId);
    if (!target) return;

    event.preventDefault();
    this.closeMenu();
    const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches || document.documentElement.classList.contains('gf-a11y-reduce-motion');
    target.scrollIntoView({ behavior: reduceMotion ? 'auto' : 'smooth', block: 'start' });

    // El enlace para saltar al contenido también debe mover el foco del teclado.
    if (sectionId === 'contenido') target.focus({ preventScroll: true });
  }
}
