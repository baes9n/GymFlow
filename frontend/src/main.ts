import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter, withInMemoryScrolling, withViewTransitions } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideZoneChangeDetection } from '@angular/core';
import { App } from './app/app';
import { routes } from './app/app.routes';
import { authInterceptor } from './app/core/auth.interceptor';
bootstrapApplication(App, { providers: [provideZoneChangeDetection({ eventCoalescing: true }), provideRouter(
    routes,
    withInMemoryScrolling({ scrollPositionRestoration: 'enabled', anchorScrolling: 'enabled' }),
    withViewTransitions({
      onViewTransitionCreated: ({ transition }) => {
        if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
          transition.skipTransition();
        }
      }
    })
  ), provideHttpClient(withInterceptors([authInterceptor]))] }).catch(console.error);
