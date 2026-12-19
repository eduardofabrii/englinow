// Só checagem de tipo: o build quebra se os tipos de content.ts e os exemplos do /contract divergirem
// (campo a mais ou a menos dos dois lados). Nada daqui entra no bundle.
// shortcut: não pega campo obrigatório marcado como opcional nos tipos (inofensivo para o site); gerar os tipos do schema se isso importar.
import type news from '../../../contract/examples/news.json';
import type index from '../../../contract/examples/index.json';
import type { Index, News } from './content';

// O TypeScript lê JSON com tipos largos ("world" vira string) e os exemplos trazem todo campo opcional.
type Widen<T> = T extends string ? string
  : T extends number ? number
  : T extends boolean ? boolean
  : T extends (infer U)[] ? Widen<U>[]
  : { [K in keyof T]-?: Widen<T[K]> };
type Equal<A, B> = (<T>() => T extends A ? 1 : 2) extends <T>() => T extends B ? 1 : 2 ? true : false;

export const newsMatchesContract: Equal<Widen<News>, Widen<typeof news>> = true;
export const indexMatchesContract: Equal<Widen<Index>, Widen<typeof index>> = true;
