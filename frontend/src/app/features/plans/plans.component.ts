import { Component, inject, signal, viewChild } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { PlanApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError, Plan, PlanRequest } from '../../core/models';
import { UiService } from '../../core/ui/ui.service';
import { StateComponent, errorText } from '../../shared/state/state.component';
import { PlanFormComponent } from '../plan/plan-form.component';

@Component({
  selector: 'app-plans',
  imports: [RouterLink, TPipe, StateComponent, PlanFormComponent],
  template: `
    <div class="page-head">
      <h1>{{ 'plans.title' | t }}</h1>
      <div class="row">
        <button type="button" class="btn" (click)="sample()" [disabled]="busy()">
          {{ 'landing.try' | t }}
        </button>
        <button
          type="button"
          class="btn primary"
          data-testid="new-plan"
          (click)="creating.set(true)"
        >
          {{ 'plans.new' | t }}
        </button>
      </div>
    </div>

    @if (creating()) {
      <section class="card">
        <h2 class="no-top">{{ 'plan.form.title' | t }}</h2>
        <app-plan-form
          [busy]="busy()"
          [error]="formError()"
          (saved)="create($event)"
          (cancelled)="creating.set(false)"
        />
      </section>
    }

    <app-state
      [loading]="loading()"
      [error]="error()"
      [empty]="!plans().length && !creating()"
      [emptyText]="'plans.empty' | t"
      (retry)="load()"
    >
      <ul class="list">
        @for (p of plans(); track p.id) {
          <li class="card item">
            <a [routerLink]="['/plans', p.id]" class="title">{{ p.name }}</a>
            <span class="muted">{{ p.university }} {{ p.term }}</span>
            <span class="row">
              <span class="pill">{{ 'plans.courses' | t: { n: p.courseCount } }}</span>
              @if (p.sample) {
                <span class="pill accent">{{ 'plans.sample' | t }}</span>
              }
            </span>
            <button type="button" class="link danger-link" (click)="remove(p)">
              {{ 'common.delete' | t }}
            </button>
          </li>
        }
      </ul>
    </app-state>
  `,
  styles: `
    .list {
      list-style: none;
      padding: 0;
      margin: 0;
      display: grid;
      gap: 0.7rem;
    }
    .item {
      display: grid;
      grid-template-columns: 1fr auto;
      gap: 0.2rem 1rem;
      align-items: center;
    }
    .item .title {
      font-weight: 700;
      font-size: 1.1rem;
      text-decoration: none;
      color: var(--ink);
    }
    .danger-link {
      color: var(--danger);
      justify-self: end;
    }
    .no-top {
      margin-top: 0;
    }
  `,
})
export class PlansComponent {
  private readonly api = inject(PlanApi);
  private readonly router = inject(Router);
  private readonly ui = inject(UiService);
  private readonly i18n = inject(I18nService);
  private readonly formRef = viewChild(PlanFormComponent);

  readonly plans = signal<Plan[]>([]);
  readonly loading = signal(true);
  readonly error = signal<ApiError | null>(null);
  readonly creating = signal(false);
  readonly busy = signal(false);
  readonly formError = signal<string | null>(null);

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.list().subscribe({
      next: (plans) => {
        this.plans.set(plans);
        this.loading.set(false);
        if (!plans.length) {
          this.creating.set(true);
        }
      },
      error: (e: ApiError) => {
        this.error.set(e);
        this.loading.set(false);
      },
    });
  }

  create(body: PlanRequest): void {
    this.busy.set(true);
    this.formError.set(null);
    this.api.create(body).subscribe({
      next: (plan) => void this.router.navigate(['/plans', plan.id, 'courses']),
      error: (e: ApiError) => {
        if (!this.formRef()?.showServerErrors(e)) {
          this.formError.set(errorText(e, this.i18n));
        }
        this.busy.set(false);
      },
    });
  }

  sample(): void {
    this.busy.set(true);
    this.api.createSample().subscribe({
      next: (id) => void this.router.navigate(['/plans', id, 'generate']),
      error: (e: ApiError) => {
        this.ui.toast(errorText(e, this.i18n), 'error');
        this.busy.set(false);
      },
    });
  }

  async remove(plan: Plan): Promise<void> {
    const ok = await this.ui.confirm(
      this.i18n.t('common.delete'),
      this.i18n.t('plans.deleteConfirm', { name: plan.name }),
      this.i18n.t('common.delete'),
      true,
    );
    if (ok) {
      this.api.delete(plan.id).subscribe({
        next: () => this.plans.update((list) => list.filter((p) => p.id !== plan.id)),
        error: (e: ApiError) => this.ui.toast(errorText(e, this.i18n), 'error'),
      });
    }
  }
}
