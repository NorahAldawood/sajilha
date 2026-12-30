import { Component, effect, inject, input } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TPipe } from '../../core/i18n/t.pipe';
import { StateComponent } from '../../shared/state/state.component';
import { PlanContext } from './plan-context';

@Component({
  selector: 'app-plan-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, TPipe, StateComponent],
  providers: [PlanContext],
  template: `
    <div class="shell">
      <aside class="side">
        <nav class="menu" [attr.aria-label]="'plan.menu' | t">
          @for (item of menu; track item.path) {
            <a [routerLink]="item.path" routerLinkActive="on">{{ item.label | t }}</a>
          }
        </nav>
        @if (ctx.plan(); as plan) {
          <a routerLink="/plans" class="all-plans">{{ 'plan.allPlans' | t }}</a>
        }
      </aside>

      <section class="content">
        <app-state
          [loading]="!ctx.plan() && !ctx.error()"
          [error]="ctx.error()"
          (retry)="ctx.reload()"
        >
          @if (ctx.plan(); as plan) {
            <h1 class="sr-only">{{ plan.name }}</h1>
            <router-outlet />
          }
        </app-state>
      </section>
    </div>
  `,
  styles: `
    .shell {
      display: grid;
      grid-template-columns: 14rem minmax(0, 1fr);
      min-height: calc(100vh - 4rem);
    }
    .side {
      background: var(--surface);
      border-inline-end: 1px solid var(--line);
      padding: 1.6rem 0 1.2rem;
      display: flex;
      flex-direction: column;
      gap: 1.4rem;
      position: sticky;
      top: 4rem;
      height: calc(100vh - 4rem);
      overflow-y: auto;
    }
    .menu {
      display: grid;
    }
    .menu a {
      display: block;
      padding: 0.6rem 1.3rem;
      color: var(--ink-2);
      text-decoration: none;
      font-weight: 500;
      font-size: 0.95rem;
      border-inline-start: 3px solid transparent;
    }
    .menu a:hover {
      color: var(--accent);
    }
    .menu a.on {
      color: var(--navy);
      font-weight: 700;
      border-inline-start-color: var(--gold);
      background: var(--surface-2);
    }
    .plan-card {
      margin: auto 1rem 0;
      padding-top: 1rem;
      border-top: 1px solid var(--line);
      display: grid;
      gap: 0.1rem;
      font-size: 0.82rem;
      color: var(--muted);
    }
    .plan-card strong {
      color: var(--ink);
      font-size: 0.95rem;
    }
    .plan-card a {
      font-size: 0.82rem;
      margin-top: 0.3rem;
    }
    .all-plans {
      margin-top: auto;
      color: var(--muted);
      font-size: 0.85rem;
      padding-inline: 1.3rem;
    }
    .content {
      padding: 1.6rem clamp(1rem, 3vw, 2.4rem) 3rem;
      min-width: 0;
      max-width: 84rem;
    }
    @media (max-width: 900px) {
      .shell {
        grid-template-columns: 1fr;
      }
      .side {
        position: static;
        height: auto;
        border-inline-end: 0;
        border-bottom: 1px solid var(--line);
        padding: 0;
      }
      .menu {
        display: flex;
        overflow-x: auto;
        scrollbar-width: thin;
      }
      .plan-card,
      .all-plans {
        display: none;
      }
      .menu a {
        white-space: nowrap;
        border-inline-start: 0;
        border-bottom: 3px solid transparent;
        padding: 0.8rem 0.9rem;
      }
      .menu a.on {
        border-bottom-color: var(--gold);
        background: transparent;
      }
    }
  `,
})
export class PlanShellComponent {
  readonly ctx = inject(PlanContext);
  readonly planId = input.required<string>();

  readonly menu = [
    { path: 'overview', label: 'plan.tab.dashboard' },
    { path: 'courses', label: 'plan.tab.courses' },
    { path: 'preferences', label: 'plan.tab.preferences' },
    { path: 'generate', label: 'plan.tab.generate' },
    { path: 'builder', label: 'plan.tab.builder' },
    { path: 'saved', label: 'plan.tab.saved' },
    { path: 'register', label: 'plan.tab.register' },
  ] as const;

  constructor() {
    effect(() => {
      const id = Number(this.planId());
      if (id && id !== this.ctx.plan()?.id) {
        this.ctx.load(id).subscribe({ error: () => undefined });
      }
    });
  }
}
