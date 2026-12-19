// Tipos do contrato (/contract/*.schema.json). Conferidos contra os exemplos em contract.check.ts.

export type LevelCode = 'A2' | 'B1' | 'B2';
export type Category = 'world' | 'brazil' | 'politics' | 'curiosities' | 'accidents';

export type Source = { name: string; url: string };

export type Image = {
  url: string;
  alt: string;
  author: string;
  source: string;
  license: string;
  licenseUrl: string;
  pageUrl: string;
  kind: 'event' | 'illustrative';
};

export type Word = { term: string; definition: string; translation: string };

export type Level = { paragraphs: string[]; audio?: string; vocabulary: Word[] };

export type News = {
  schemaVersion: 1;
  slug: string;
  title: string;
  summary: string;
  category: Category;
  sensitive: boolean;
  publishedAt: string;
  updatedAt: string;
  sources: Source[];
  image?: Image;
  levels: Record<LevelCode, Level>;
};

export type IndexEntry = Pick<News, 'slug' | 'title' | 'summary' | 'category' | 'publishedAt' | 'image'>;

export type Index = { schemaVersion: 1; generatedAt: string; news: IndexEntry[] };
