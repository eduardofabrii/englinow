import { ChangeDetectionStrategy, Component, computed, effect, inject, input, signal } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { Meta, Title } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';

import type { Index, IndexEntry, News } from './content';
import { LevelService } from './level';
import { mark } from './text';
import { CATEGORY, Icon, date, day, time } from './ui';

// Card de notícia com a cor e o ícone da categoria.
@Component({
  selector: 'app-news-card',
  imports: [RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <a class="card" [class]="'cat-' + news().category" [routerLink]="['/news', news().slug]">
      <span class="card-icon"><app-icon [name]="news().category" /></span>
      <span class="card-text">
        <span class="cat">{{ label() }}</span>
        <span class="card-title">{{ news().title }}</span>
      </span>
      <span class="card-go"><app-icon name="chevron" /></span>
    </a>
  `,
})
export class NewsCard {
  news = input.required<IndexEntry>();
  label = computed(() => CATEGORY[this.news().category]);
}

@Component({
  imports: [RouterLink, Icon, NewsCard],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="wrap">
      <header class="hello">
        <div>
          @if (index.value(); as i) {
            <p class="kicker">{{ day(i.generatedAt) }}</p>
          }
          <h1>Notícias de hoje</h1>
          <p class="lede desktop">As notícias mais comentadas do dia, em inglês, no seu nível.</p>
        </div>
        <span class="avatar"><img src="/img/mascote-avatar.webp" alt="" width="84" height="93" /></span>
      </header>

      @if (index.value(); as i) {
        @if (i.news[0]; as top) {
          <div class="today">
            <a class="feature" [class]="'cat-' + top.category" [routerLink]="['/news', top.slug]">
              <span class="cover">
                <span class="tag">{{ category[top.category] }}</span>
                <app-icon [name]="top.category" />
              </span>
              <span class="feature-body">
                <span class="feature-title">{{ top.title }}</span>
                <span class="feature-summary">{{ top.summary }}</span>
                <span class="feature-foot">
                  <span class="muted">Nível {{ level() }}</span>
                  <span class="button">Ler a notícia <app-icon name="chevron" /></span>
                </span>
              </span>
            </a>
            @if (side().length) {
              <h2 class="section mobile">Mais notícias <small>Atualizado às {{ time(i.generatedAt) }}</small></h2>
              <div class="side">
                @for (n of side(); track n.slug) { <app-news-card [news]="n" /> }
              </div>
            }
          </div>
          @if (more().length) {
            <section class="more">
              <h2 class="section desktop">Mais notícias <small>Atualizado às {{ time(i.generatedAt) }}</small></h2>
              <div class="grid">
                @for (n of more(); track n.slug) { <app-news-card [news]="n" /> }
              </div>
            </section>
          }
        }
      } @else if (index.error()) {
        <p class="muted">Não deu para carregar as notícias. Tente de novo em instantes.</p>
      }
    </div>
  `,
})
export class Home {
  protected index = httpResource<Index>(() => '/content/index.json');
  protected level = inject(LevelService).level;
  protected category = CATEGORY;
  protected day = day;
  protected time = time;
  // no desktop, as 3 depois do destaque vão na coluna ao lado; o resto vai na grade
  protected side = computed(() => this.index.value()?.news.slice(1, 4) ?? []);
  protected more = computed(() => this.index.value()?.news.slice(4) ?? []);
}

// Player mínimo: tocar e pausar, barra, tempos e velocidade.
@Component({
  selector: 'app-player',
  imports: [Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="player">
      <audio #a preload="metadata" [src]="src()" (timeupdate)="now.set(a.currentTime)" (loadedmetadata)="total.set(a.duration)"
        (play)="playing.set(true)" (pause)="playing.set(false)"></audio>
      <button type="button" class="play" [attr.aria-label]="playing() ? 'Pausar' : 'Ouvir'" (click)="a.paused ? a.play() : a.pause()">
        <app-icon [name]="playing() ? 'pause' : 'play'" />
      </button>
      <div class="progress">
        <div class="progress-top">
          <span>Ouvir · voz em inglês</span>
          <button type="button" class="speed" aria-label="Velocidade" (click)="a.playbackRate = nextRate()">{{ rate() }}×</button>
        </div>
        <input type="range" min="0" [max]="total() || 0" step="0.1" [value]="now()" aria-label="Posição do áudio"
          (input)="a.currentTime = +$any($event.target).value" />
        <div class="times"><span>{{ clock(now()) }}</span><span>{{ clock(total()) }}</span></div>
      </div>
    </div>
  `,
})
export class Player {
  src = input.required<string>();
  protected now = signal(0);
  protected total = signal(0);
  protected playing = signal(false);
  protected rate = signal(1);

  protected nextRate() {
    const rates = [1, 1.25, 0.75];
    this.rate.set(rates[(rates.indexOf(this.rate()) + 1) % rates.length]);
    return this.rate();
  }

  protected clock(s: number) {
    if (!isFinite(s)) s = 0;
    return `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, '0')}`;
  }
}

@Component({
  imports: [RouterLink, Icon, Player],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (news.value(); as n) {
      <div class="wrap news" [class]="'cat-' + n.category">
        <header class="news-head">
          <a class="back-link desktop" routerLink="/"><app-icon name="back" /> Notícias de hoje</a>
          <p class="meta">
            <span class="cat">{{ category[n.category] }}</span>
            · {{ date(n.updatedAt) }}, {{ time(n.updatedAt) }}<span class="desktop"> · {{ sourcesLabel() }}</span>
          </p>
          <h1>{{ n.title }}</h1>
        </header>

        <div class="columns">
          <article lang="en">
            @if (text()?.audio; as audio) {
              <app-player [src]="audio" />
            }
            <div class="body">
              @for (p of paragraphs(); track $index) {
                <p>
                  @for (piece of p; track $index) {
                    <!-- trechos em elementos: o espaço do template não entra no texto -->
                    @if (piece.word) { <mark>{{ piece.text }}</mark> } @else { <span>{{ piece.text }}</span> }
                  }
                </p>
              }
            </div>
            @if (text()?.vocabulary?.length) {
              <p class="hint" lang="pt-BR">As palavras em azul estão no vocabulário <span class="mobile">abaixo</span><span class="desktop">ao lado</span>.</p>
            }
          </article>

          <aside>
            @if (text()?.vocabulary?.length) {
              <section class="box" aria-labelledby="vocab">
                <h2 id="vocab">Vocabulário <small>{{ text()!.vocabulary.length }} palavras</small></h2>
                <ul class="rows">
                  @for (w of text()!.vocabulary; track w.term) {
                    <li class="word">
                      <span><b lang="en">{{ w.term }}</b><span lang="en">{{ w.definition }}</span></span>
                      <span class="pt">{{ w.translation }}</span>
                    </li>
                  }
                </ul>
              </section>
            }
            <p class="ai-note">
              <app-icon name="curiosities" />
              <span>Texto escrito por IA a partir de {{ sourcesLabel() }}.
                @if (n.sources.length > 1) { A notícia só é publicada quando pelo menos dois deles confirmam o mesmo fato. }
              </span>
            </p>
            <section class="box" aria-labelledby="fontes">
              <h2 id="fontes">Fontes <small>{{ sourcesLabel() }}</small></h2>
              <ul class="rows">
                @for (s of n.sources; track s.url) {
                  <li><a class="source" [href]="s.url" target="_blank" rel="noopener">{{ s.name }} <app-icon name="link" /></a></li>
                }
              </ul>
            </section>
          </aside>
        </div>
      </div>
    } @else if (news.error()) {
      <div class="wrap news"><h1>Notícia não encontrada</h1><p><a routerLink="/">Ver as notícias de hoje</a></p></div>
    }
  `,
})
export class NewsPage {
  slug = input.required<string>();
  protected news = httpResource<News>(() => `/content/news/${this.slug()}.json`);
  private level = inject(LevelService).level;
  protected text = computed(() => this.news.value()?.levels[this.level()]);
  protected paragraphs = computed(() => {
    const t = this.text();
    const terms = t?.vocabulary.map((w) => w.term) ?? [];
    return t?.paragraphs.map((p) => mark(p, terms)) ?? [];
  });
  protected sourcesLabel = computed(() => {
    const k = this.news.value()?.sources.length ?? 0;
    return k === 1 ? '1 veículo' : `${k} veículos`;
  });
  protected category = CATEGORY;
  protected date = date;
  protected time = time;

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

@Component({
  imports: [Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="wrap about">
      <h1>Sobre</h1>
      <div class="hero">
        <img src="/img/mascote.webp" alt="Mascote do englinow: um livro azul sorridente segurando um jornal" width="216" height="240" />
        <span class="logo dark big">engli<span>now</span></span>
        <p class="tagline" lang="en">English, every day.</p>
      </div>

      <h2 class="label">Como funciona</h2>
      <ul class="how">
        @for (h of how; track h.img) {
          <li><img [src]="'/img/icone-' + h.img + '.webp'" alt="" width="76" height="76" />{{ h.text }}</li>
        }
      </ul>

      <h2 class="label">Projeto</h2>
      <ul class="box rows links-list">
        <li>
          <a href="https://github.com/eduardofabrii/englinow" target="_blank" rel="noopener">
            <span class="badge navy"><app-icon name="code" /></span>Código aberto no GitHub<app-icon name="chevron" />
          </a>
        </li>
        <li>
          <a href="https://github.com/eduardofabrii/englinow/tree/main/openspec/specs" target="_blank" rel="noopener">
            <span class="badge blue"><app-icon name="curiosities" /></span>Como a IA escreve e confere<app-icon name="chevron" />
          </a>
        </li>
      </ul>
    </div>
  `,
})
export class About {
  protected how = [
    { img: 'noticias', text: 'Notícias reais, todo dia às 06:00.' },
    { img: 'niveis', text: 'Três níveis: A2, B1 e B2.' },
    { img: 'audio', text: 'Áudio em inglês, no seu ritmo.' },
    { img: 'checagem', text: 'IA que cruza os fatos de vários veículos.' },
  ];
}
