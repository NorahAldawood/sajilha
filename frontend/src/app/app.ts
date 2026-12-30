import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';
import { AuthService } from './core/auth/auth.service';
import { I18nService } from './core/i18n/i18n.service';
import { TPipe } from './core/i18n/t.pipe';
import { UiService } from './core/ui/ui.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, TPipe],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  readonly auth = inject(AuthService);
  readonly i18n = inject(I18nService);
  readonly ui = inject(UiService);
  private readonly router = inject(Router);

  readonly url = toSignal(
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      map((e) => e.urlAfterRedirects),
    ),
    { initialValue: '/' },
  );
  readonly wide = computed(
    () =>
      /^\/(plans\/\d+|login|register)/.test(this.url()) ||
      this.url() === '/' ||
      this.url().startsWith('/?'),
  );
  readonly initial = computed(() => {
    const me = this.auth.me();
    const source = (me?.displayName || me?.email || '').trim();
    return source ? source[0].toUpperCase() : '؟';
  });

  signOut(): void {
    this.auth.logout().subscribe({ complete: () => void this.router.navigate(['/']) });
  }
}
