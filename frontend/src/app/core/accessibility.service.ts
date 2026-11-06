import { Injectable, signal } from '@angular/core';

export type UiScale = 90 | 100 | 110 | 125 | 150;
export type UiSpacing = 'normal' | 'amplio' | 'maximo';

export interface AccessibilitySettings {
  scale: UiScale;
  spacing: UiSpacing;
  highContrast: boolean;
  readableFont: boolean;
  underlineLinks: boolean;
  strongFocus: boolean;
  reduceMotion: boolean;
  largeTargets: boolean;
  largeCursor: boolean;
  readingGuide: boolean;
  hideDecorativeImages: boolean;
  darkMode: boolean;
  speechOnHover: boolean;
  speechRate: number;
}

const STORAGE_KEY = 'gymflow:accessibility:v1';
const DEFAULTS: AccessibilitySettings = {
  scale: 100,
  spacing: 'normal',
  highContrast: false,
  readableFont: false,
  underlineLinks: false,
  strongFocus: false,
  reduceMotion: false,
  largeTargets: false,
  largeCursor: false,
  readingGuide: false,
  hideDecorativeImages: false,
  darkMode: false,
  speechOnHover: false,
  speechRate: 1
};

const FLAGS: ReadonlyArray<[keyof AccessibilitySettings, string]> = [
  ['highContrast', 'gf-a11y-contrast'],
  ['readableFont', 'gf-a11y-readable'],
  ['underlineLinks', 'gf-a11y-links'],
  ['strongFocus', 'gf-a11y-focus'],
  ['reduceMotion', 'gf-a11y-reduce-motion'],
  ['largeTargets', 'gf-a11y-targets'],
  ['largeCursor', 'gf-a11y-cursor'],
  ['readingGuide', 'gf-a11y-guide'],
  ['hideDecorativeImages', 'gf-a11y-decorations'],
  ['darkMode', 'gf-a11y-dark']
];

@Injectable({ providedIn: 'root' })
export class AccessibilityService {
  readonly open = signal(false);
  readonly settings = signal<AccessibilitySettings>(this.load());

  constructor() {
    this.apply(this.settings());
  }

  private load(): AccessibilitySettings {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return { ...DEFAULTS };
      const saved: unknown = JSON.parse(raw);
      if (!saved || typeof saved !== 'object') return { ...DEFAULTS };
      const data = saved as Record<string, unknown>;
      const result = { ...DEFAULTS };
      if ([90, 100, 110, 125, 150].includes(Number(data['scale']))) {
        result.scale = Number(data['scale']) as UiScale;
      }
      if (['normal', 'amplio', 'maximo'].includes(String(data['spacing']))) {
        result.spacing = data['spacing'] as UiSpacing;
      }
      for (const [flag] of FLAGS) {
        if (typeof data[flag] === 'boolean') (result as unknown as Record<string, unknown>)[flag] = data[flag];
      }
      if (typeof data['speechOnHover'] === 'boolean') result.speechOnHover = data['speechOnHover'];
      if (typeof data['speechRate'] === 'number' && Number.isFinite(data['speechRate'])) {
        result.speechRate = Math.max(0.75, Math.min(1.25, data['speechRate']));
      }
      return result;
    } catch {
      return { ...DEFAULTS };
    }
  }

  update<K extends keyof AccessibilitySettings>(key: K, value: AccessibilitySettings[K]): void {
    this.set({ ...this.settings(), [key]: value });
  }

  reset(): void {
    this.set({ ...DEFAULTS });
  }

  private set(next: AccessibilitySettings): void {
    this.settings.set(next);
    this.apply(next);
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(next)); } catch { /* browser blocks storage */ }
  }

  private apply(settings: AccessibilitySettings): void {
    const root = document.documentElement;
    root.style.setProperty('--gf-a11y-zoom', `${settings.scale / 100}`);
    root.dataset['gfA11ySpacing'] = settings.spacing;
    root.style.colorScheme = settings.darkMode ? 'dark' : 'light';
    for (const [key, className] of FLAGS) {
      root.classList.toggle(className, Boolean(settings[key]));
    }
  }
}
