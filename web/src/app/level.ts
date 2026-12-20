import { Injectable, PLATFORM_ID, inject, signal } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';

import type { LevelCode } from './content';

export const LEVELS: { code: LevelCode; name: string }[] = [
  { code: 'A2', name: 'Beginner' },
  { code: 'B1', name: 'Intermediate' },
  { code: 'B2', name: 'Advanced' },
];

const KEY = 'englinow.level';

// Nível do leitor. O prerender sai em B1; o nível salvo entra depois da hidratação (App.restore).
@Injectable({ providedIn: 'root' })
export class LevelService {
  private browser = isPlatformBrowser(inject(PLATFORM_ID));
  readonly level = signal<LevelCode>('B1');

  choose(code: LevelCode) {
    this.level.set(code);
    if (this.browser) localStorage.setItem(KEY, code);
  }

  restore() {
    const saved = this.browser ? localStorage.getItem(KEY) : null;
    if (LEVELS.some((l) => l.code === saved)) this.level.set(saved as LevelCode);
  }
}
