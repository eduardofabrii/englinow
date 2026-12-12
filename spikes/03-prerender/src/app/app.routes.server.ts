import { readFileSync } from 'node:fs';
import { RenderMode, ServerRoute } from '@angular/ssr';

export const serverRoutes: ServerRoute[] = [
  {
    path: 'news/:slug',
    renderMode: RenderMode.Prerender,
    // roda no build (Node): uma página por notícia do índice
    async getPrerenderParams() {
      const index = JSON.parse(readFileSync('public/content/index.json', 'utf8'));
      return index.news.map((n: { slug: string }) => ({ slug: n.slug }));
    },
  },
  { path: '**', renderMode: RenderMode.Prerender },
];
