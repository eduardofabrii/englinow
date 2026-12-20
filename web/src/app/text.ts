// Quebra um parágrafo em trechos, marcando as palavras que começam com um termo do vocabulário.

export type Piece = { text: string; word: boolean };

const escape = (s: string) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

export function mark(text: string, terms: string[]): Piece[] {
  const alts = terms.filter((t) => t.trim()).map(escape).sort((a, b) => b.length - a.length);
  if (!alts.length) return [{ text, word: false }];
  // o termo começa uma palavra e pode ter sufixo (researcher → researchers)
  const re = new RegExp(`(?<![\\p{L}\\p{N}])(?:${alts.join('|')})\\p{L}*`, 'giu');
  const out: Piece[] = [];
  let last = 0;
  for (const m of text.matchAll(re)) {
    if (m.index > last) out.push({ text: text.slice(last, m.index), word: false });
    out.push({ text: m[0], word: true });
    last = m.index + m[0].length;
  }
  if (last < text.length) out.push({ text: text.slice(last), word: false });
  return out;
}
