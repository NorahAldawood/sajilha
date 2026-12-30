import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ScheduleApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError, SavedSchedule } from '../../core/models';
import { UiService } from '../../core/ui/ui.service';
import { StateComponent, errorText } from '../../shared/state/state.component';
import { WeekCalendarComponent } from '../../shared/week-calendar/week-calendar.component';
import { PlanContext } from '../plan/plan-context';

@Component({
  selector: 'app-saved',
  imports: [RouterLink, TPipe, StateComponent, WeekCalendarComponent],
  template: `
    <h2 style="margin-top:0">{{ 'saved.title' | t }}</h2>
    <app-state
      [loading]="loading()"
      [error]="error()"
      [empty]="!items().length"
      [emptyText]="'saved.empty' | t"
      (retry)="load()"
    >
      <a empty-action routerLink="../generate" class="btn primary">{{ 'dash.goGenerate' | t }}</a>
      <ul class="grid">
        @for (s of items(); track s.id) {
          <li class="card item">
            <div class="row between">
              <strong>{{ s.label }}</strong>
              <span class="row">
                @if (s.selected) {
                  <span class="pill accent">{{ 'saved.selected' | t }}</span>
                }
                @if (s.kind === 'FINAL') {
                  <span class="pill ok">{{ 'saved.final' | t }}</span>
                }
              </span>
            </div>
            <span class="muted small"
              >{{ s.stats.creditHours }} {{ 'common.credits' | t }} · {{ 'stats.score' | t }}
              {{ s.score.total }}</span
            >
            <app-week-calendar
              [sections]="s.sections"
              [workingDays]="ctx.workingDays()"
              [compact]="true"
            />
            <div class="row">
              <a class="btn small primary" [routerLink]="[s.id]">{{ 'saved.open' | t }}</a>
              <button type="button" class="btn small ghost" (click)="remove(s)">
                {{ 'common.delete' | t }}
              </button>
            </div>
          </li>
        }
      </ul>
    </app-state>
  `,
  styles: `
    .grid {
      list-style: none;
      padding: 0;
      margin: 0;
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(min(100%, 20rem), 1fr));
      gap: 1rem;
    }
    .item {
      display: grid;
      gap: 0.5rem;
    }
    .small {
      font-size: 0.85rem;
    }
  `,
})
export class SavedComponent {
  readonly ctx = inject(PlanContext);
  private readonly api = inject(ScheduleApi);
  private readonly ui = inject(UiService);
  private readonly i18n = inject(I18nService);
  readonly items = signal<SavedSchedule[]>([]);
  readonly loading = signal(true);
  readonly error = signal<ApiError | null>(null);

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.list(this.ctx.planId()).subscribe({
      next: (list) => {
        this.items.set(list);
        this.loading.set(false);
      },
      error: (e: ApiError) => {
        this.error.set(e);
        this.loading.set(false);
      },
    });
  }

  async remove(s: SavedSchedule): Promise<void> {
    const ok = await this.ui.confirm(
      this.i18n.t('common.delete'),
      this.i18n.t('saved.deleteConfirm', { label: s.label }),
      this.i18n.t('common.delete'),
      true,
    );
    if (ok) {
      this.api.delete(s.id).subscribe({
        next: () => this.items.update((l) => l.filter((x) => x.id !== s.id)),
        error: (e: ApiError) => this.ui.toast(errorText(e, this.i18n), 'error'),
      });
    }
  }
}
