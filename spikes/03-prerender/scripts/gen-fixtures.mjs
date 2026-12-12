// Gera N notícias falsas no formato do contrato (content/index.json + content/news/{slug}.json).
// Uso: node scripts/gen-fixtures.mjs 50
import { mkdirSync, rmSync, writeFileSync } from 'node:fs';

const n = Number(process.argv[2] ?? 50);
const dir = 'public/content';
rmSync(dir, { recursive: true, force: true });
mkdirSync(`${dir}/news`, { recursive: true });

const levels = { A2: 60, B1: 100, B2: 140 };
const index = [];
for (let i = 1; i <= n; i++) {
  const slug = `2026-12-12-sample-story-${i}`;
  const title = `Sample story number ${i}`;
  const news = {
    slug, title, category: ['world', 'brazil', 'curiosities'][i % 3],
    publishedAt: '2026-12-12T09:00:00Z', updatedAt: '2026-12-12T09:00:00Z',
    sources: [{ name: 'G1', url: 'https://g1.globo.com/' }, { name: 'Folha', url: 'https://www.folha.uol.com.br/' }],
    levels: Object.fromEntries(Object.entries(levels).map(([lv, words]) => [lv, {
      text: Array.from({ length: words }, (_, w) => `word${w}`).join(' ') + ` (${lv} text of story ${i}).`,
      audio: `/audio/${slug}-${lv}.mp3`,
      vocabulary: [{ word: 'explosion', definition: 'a sudden loud burst' }],
    }])),
  };
  writeFileSync(`${dir}/news/${slug}.json`, JSON.stringify(news));
  index.push({ slug, title, category: news.category, publishedAt: news.publishedAt });
}
writeFileSync(`${dir}/index.json`, JSON.stringify({ generatedAt: new Date().toISOString(), news: index }));
console.log(`${n} notícias em ${dir}`);
