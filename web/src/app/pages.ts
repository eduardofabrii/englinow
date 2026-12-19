import { Component, effect, inject, input } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { Meta, Title } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';

import type { Index, News } from './content';

@Component({
  imports: [RouterLink],
  template: `
    <h1>englinow</h1>
    <ul>
      @for (n of index.value()?.news; track n.slug) {
        <li><a [routerLink]="['/news', n.slug]">{{ n.title }}</a></li>
      }
    </ul>
  `,
})
export class Home {
  index = httpResource<Index>(() => '/content/index.json');
}

@Component({
  imports: [RouterLink],
  template: `
    <a routerLink="/">← home</a>
    @if (news.value(); as n) {
      <h1>{{ n.title }}</h1>
      @for (p of n.levels.B1.paragraphs; track $index) {
        <p>{{ p }}</p>
      }
      @if (n.levels.B1.audio; as audio) {
        <audio controls preload="none" [src]="audio"></audio>
      }
    }
  `,
})
export class NewsPage {
  slug = input.required<string>();
  news = httpResource<News>(() => `/content/news/${this.slug()}.json`);

  constructor() {
    const title = inject(Title), meta = inject(Meta);
    effect(() => {
      const n = this.news.value();
      if (!n) return;
      title.setTitle(`${n.title} · englinow`);
      meta.updateTag({ name: 'description', content: n.summary });
    });
  }
}
