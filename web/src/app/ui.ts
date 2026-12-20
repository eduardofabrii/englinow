import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';

import type { Category } from './content';
import { LEVELS, LevelService } from './level';

export const CATEGORY: Record<Category, string> = {
  world: 'Mundo',
  brazil: 'Brasil',
  politics: 'Política',
  curiosities: 'Curiosidades',
  accidents: 'Acidentes',
};

const TZ = 'America/Sao_Paulo';

// "sexta, 19 de dezembro"
export const day = (iso: string) =>
  new Intl.DateTimeFormat('pt-BR', { weekday: 'long', day: 'numeric', month: 'long', timeZone: TZ })
    .format(new Date(iso))
    .replace('-feira', '');

// "19 de dezembro"
export const date = (iso: string) =>
  new Intl.DateTimeFormat('pt-BR', { day: 'numeric', month: 'long', timeZone: TZ }).format(new Date(iso));

// "06:00"
export const time = (iso: string) =>
  new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit', timeZone: TZ }).format(new Date(iso));

export type IconName =
  | Category
  | 'play' | 'pause' | 'today' | 'about' | 'back' | 'share' | 'link' | 'code' | 'chevron';

// Ícones de linha do protótipo v2 (Figma, página Componentes), desenhados em 24×24.
@Component({
  selector: 'app-icon',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'icon', 'aria-hidden': 'true' },
  template: `
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
      @switch (name()) {
        @case ('world') {
          <circle cx="12" cy="12" r="10" /><path d="M2 12h20M12 2a15.3 15.3 0 0 1 0 20 15.3 15.3 0 0 1 0-20Z" />
        }
        @case ('brazil') {
          <path d="M12 21s-7-6.2-7-11.5a7 7 0 0 1 14 0C19 14.8 12 21 12 21Z" /><circle cx="12" cy="9.5" r="2.5" />
        }
        @case ('politics') { <path d="M3 21h18M6 17v-6M10 17v-6M14 17v-6M18 17v-6M12 3l8 5H4l8-5Z" /> }
        @case ('curiosities') { <path d="m12 3 1.9 5.8L20 11l-6.1 2.2L12 19l-1.9-5.8L4 11l6.1-2.2L12 3Z" /> }
        @case ('accidents') {
          <path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0Z" /><path d="M12 9v4M12 17h.01" />
        }
        @case ('play') { <path d="M8 5.6v12.8c0 .8.9 1.3 1.6.9l10-6.4a1 1 0 0 0 0-1.8l-10-6.4c-.7-.4-1.6.1-1.6.9Z" fill="currentColor" stroke="none" /> }
        @case ('pause') { <path d="M7 5h3.5v14H7zM13.5 5H17v14h-3.5z" fill="currentColor" stroke="none" /> }
        @case ('today') {
          <path d="M4 22h16a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2H8a2 2 0 0 0-2 2v16a2 2 0 0 1-4 0v-9c0-1.1.9-2 2-2h2M18 14h-8M15 18h-5M10 6h8v4h-8V6Z" />
        }
        @case ('about') { <circle cx="12" cy="12" r="10" /><path d="M12 16v-4M12 8h.01" /> }
        @case ('back') { <path d="m15 18-6-6 6-6" /> }
        @case ('share') { <path d="M12 2v13M16 6l-4-4-4 4M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8" /> }
        @case ('link') { <path d="M15 3h6v6M10 14 21 3M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6" /> }
        @case ('code') { <path d="m16 18 6-6-6-6M8 6l-6 6 6 6" /> }
        @case ('chevron') { <path d="m9 18 6-6-6-6" /> }
      }
    </svg>
  `,
})
export class Icon {
  name = input.required<IconName>();
}

// Seletor de nível: "A2" no celular, "A2 · Beginner" no desktop.
@Component({
  selector: 'app-level-picker',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="levels" role="group" aria-label="Nível de inglês">
      @for (l of levels; track l.code) {
        <button type="button" [attr.aria-pressed]="l.code === service.level()" (click)="service.choose(l.code)">
          {{ l.code }}<span class="wide"> · {{ l.name }}</span>
        </button>
      }
    </div>
  `,
})
export class LevelPicker {
  protected service = inject(LevelService);
  protected levels = LEVELS;
}
