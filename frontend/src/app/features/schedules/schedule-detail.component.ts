import { Component, effect, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { RegistrationApi, ScheduleApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError, SavedSchedule } from '../../core/models';
import { UiService } from '../../core/ui/ui.service';
import { ExportButtonsComponent } from '../../shared/export-buttons/export-buttons.component';
import { ScheduleTableComponent } from '../../shared/schedule-table/schedule-table.component';
import { ScoreComponent } from '../../shared/score/score.component';
import { StateComponent, errorText } from '../../shared/state/state.component';
import { StatsComponent } from '../../shared/stats/stats.component';
import { WeekCalendarComponent } from '../../shared/week-calendar/week-calendar.component';
import { PlanContext } from '../plan/plan-context';

@Component({
  selector: 'app-schedule-detail',
  imports: [
    RouterLink,
    TPipe,
    StateComponent,
    StatsComponent,
    ScoreComponent,
    WeekCalendarComponent,
    ScheduleTableComponent,
    ExportButtonsComponent,
  ],
  template: `
    <app-state [loading]="loading()" [error]="error()" (retry)="load()">
      @if (schedule(); as s) {
        <div class="page-head">
          <div>
            <h2 class="no-top">{{ s.label }}</h2>
            @if (s.selected) {
              <span class="pill accent">{{ 'saved.selected' | t }}</span>
            }
            @if (s.kind === 'FINAL') {
              <span class="pill ok">{{ 'saved.final' | t }}</span>
            }
          </div>
          <div class="row">
            @if (!s.selected && s.kind === 'PLANNED') {
              <button type="button" class="btn" (click)="select()">{{ 'gen.select' | t }}</button>
            }
            @if (s.kind === 'PLANNED') {
              <button
                type="button"
                class="btn primary"
                (click)="startRegistration()"
                data-testid="start-registration"
              >
                {{ 'schedule.startRegistration' | t }}
              </button>
            }
          </div>
        </div>
        <div class="stack">
          <app-stats [stats]="s.stats" [score]="s.score" />
          <app-week-calendar [sections]="s.sections" [workingDays]="ctx.workingDays()" />
          <app-export-buttons [scheduleId]="s.id" />
          <h3>{{ 'schedule.table' | t }}</h3>
          <app-schedule-table [sections]="s.sections" />
          <details class="card">
            <summary>{{ 'gen.why' | t }}</summary>
            <app-score [score]="s.score" />
          </details>
          <a routerLink="../" class="btn ghost">{{ 'common.back' | t }}</a>
        </div>
      }
    </app-state>
  `,
  styles: `
    .no-top {
      margin: 0 0 0.3rem;
    }
  `,
})
export class ScheduleDetailComponent {
  readonly ctx = inject(PlanContext);
  private readonly api = inject(ScheduleApi);
  private readonly registration = inject(RegistrationApi);
  private readonly router = inject(Router);
  private readonly ui = inject(UiService);
  private readonly i18n = inject(I18nService);
  readonly scheduleId = input.required<string>();
  readonly schedule = signal<SavedSchedule | null>(null);
  readonly loading = signal(true);
  readonly error = signal<ApiError | null>(null);

  constructor() {
    effect(() => {
      this.scheduleId();
      this.load();
    });
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.get(Number(this.scheduleId())).subscribe({
      next: (s) => {
        this.schedule.set(s);
        this.loading.set(false);
      },
      error: (e: ApiError) => {
        this.error.set(e);
        this.loading.set(false);
      },
    });
  }

  select(): void {
    this.api.select(Number(this.scheduleId())).subscribe({
      next: (s) => {
        this.schedule.set(s);
        this.ui.toast(this.i18n.t('gen.selectedToast'));
      },
      error: (e: ApiError) => this.ui.toast(errorText(e, this.i18n), 'error'),
    });
  }

  startRegistration(): void {
    this.registration.start(Number(this.scheduleId())).subscribe({
      next: () => void this.router.navigate(['/plans', this.ctx.planId(), 'register']),
      error: (e: ApiError) => {
        if (e.code === 'SESSION_ALREADY_ACTIVE') {
          void this.router.navigate(['/plans', this.ctx.planId(), 'register']);
        } else {
          this.ui.toast(errorText(e, this.i18n), 'error');
        }
      },
    });
  }
}
