import { Component, effect, inject, input } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { Meta, Title } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';

type Level = { text: string; audio: string };
type News = { slug: string; title: string; levels: Record<'A2' | 'B1' | 'B2', Level> };
type Index = { news: { slug: string; title: string }[] };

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
      <p>{{ n.levels.B1.text }}</p>
      <audio controls preload="none" [src]="n.levels.B1.audio"></audio>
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
      meta.updateTag({ name: 'description', content: n.levels.A2.text.slice(0, 150) });
    });
  }
}
