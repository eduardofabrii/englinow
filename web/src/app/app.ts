import { ChangeDetectionStrategy, Component, afterNextRender, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';

import { LevelService } from './level';
import { Icon, LevelPicker } from './ui';

@Component({
  imports: [RouterOutlet, RouterLink, Icon, LevelPicker],
  selector: 'app-root',
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './app.html',
})
export class App {
  private router = inject(Router);
  private url = toSignal(
    this.router.events.pipe(
      filter((e) => e instanceof NavigationEnd),
      map((e) => e.urlAfterRedirects),
    ),
    { initialValue: this.router.url },
  );
  protected isNews = computed(() => this.url().startsWith('/news/'));
  protected isAbout = computed(() => this.url().startsWith('/sobre'));

  constructor() {
    const level = inject(LevelService);
    afterNextRender(() => level.restore());
  }

  protected share() {
    const url = location.href;
    if (navigator.share) navigator.share({ title: document.title, url }).catch(() => {});
    else navigator.clipboard.writeText(url);
  }
}
