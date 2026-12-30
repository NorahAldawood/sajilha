import { Component, effect, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { RegistrationApi, ScheduleApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import {
  ApiError,
  RegistrationSession,
  RegistrationSummary,
  SavedSchedule,
} from '../../core/models';
import { UiService } from '../../core/ui/ui.service';
import { ExportButtonsComponent } from '../../shared/export-buttons/export-buttons.component';
import { StateComponent, errorText } from '../../shared/state/state.component';
import { StatsComponent } from '../../shared/stats/stats.component';
import { ScheduleTableComponent } from '../../shared/schedule-table/schedule-table.component';
import { WeekCalendarComponent } from '../../shared/week-calendar/week-calendar.component';
import { PlanContext } from '../plan/plan-context';

@Component({
  selector: 'app-summary',
  imports: [
    RouterLink,
    TPipe,
    StateComponent,
    StatsComponent,
    WeekCalendarComponent,
    ScheduleTableComponent,
    ExportButtonsComponent,
  ],
  template: `
    <h2 class="no-top">{{ 'summary.title' | t }}</h2>
    <app-state [loading]="loading()" [error]="error()" (retry)="load()">
      @if (summary(); as s) {
        @if (finalSchedule(); as f) {
          <section
            class="card final"
            data-testid="registered-schedule"
            aria-labelledby="final-title"
          >
            <h3 id="final-title" class="no-top">{{ 'summary.finalSchedule' | t }}</h3>
            <div class="stack">
              <app-week-calendar [sections]="f.sections" [workingDays]="ctx.workingDays()" />
              <app-schedule-table [sections]="f.sections" />
              <app-stats [stats]="s.finalStats" />
              <app-export-buttons [scheduleId]="f.id" />
            </div>
          </section>
        }
        <dl class="kpis">
          <div class="card">
            <dt>{{ 'summary.registered' | t }}</dt>
            <dd>{{ s.progress.registered }} / {{ s.progress.total }}</dd>
          </div>
          <div class="card">
            <dt>{{ 'summary.skipped' | t }}</dt>
            <dd>{{ s.progress.skipped }}</dd>
          </div>
          <div class="card">
            <dt>{{ 'summary.alternatives' | t }}</dt>
            <dd>{{ s.alternativesUsed }}</dd>
            <span class="muted small">P1: {{ s.alternativesP1 }} · P2: {{ s.alternativesP2 }}</span>
          </div>
          <div class="card">
            <dt>{{ 'stats.credits' | t }}</dt>
            <dd>{{ s.progress.registeredCredits }} / {{ s.progress.plannedCredits }}</dd>
          </div>
        </dl>

        <h3>{{ 'summary.planVsResult' | t }}</h3>
        <div class="table-wrap">
          <table class="table">
            <thead>
              <tr>
                <th>{{ 'table.course' | t }}</th>
                <th>{{ 'summary.planned' | t }}</th>
                <th>{{ 'summary.final' | t }}</th>
                <th>{{ 'table.crn' | t }}</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              @for (c of s.courses; track c.courseCode) {
                <tr>
                  <td>
                    <strong
                      ><bdi dir="auto">{{ c.courseCode }}</bdi></strong
                    >&nbsp;·&nbsp;<span class="muted">{{ c.courseName }}</span>
                  </td>
                  <td>{{ c.plannedSectionNumber || '—' }}</td>
                  <td>
                    {{ c.finalSectionNumber || '—' }}
                    @if (c.changedFromPlan) {
                      <span class="pill warn">{{ 'summary.changed' | t }}</span>
                    }
                    @if (c.alternativeTier) {
                      <span class="pill accent">{{ 'reg.tier.' + c.alternativeTier | t }}</span>
                    }
                  </td>
                  <td>
                    <bdi dir="ltr" class="mono">{{ c.finalCrn || '—' }}</bdi>
                  </td>
                  <td>
                    <span
                      class="pill"
                      [class.ok]="c.status === 'REGISTERED'"
                      [class.bad]="c.status === 'SKIPPED'"
                    >
                      {{ 'reg.status.' + c.status | t }}</span
                    >
                    @if (c.status === 'SKIPPED') {
                      <button type="button" class="btn small" (click)="retry(c.courseCode)">
                        {{ 'summary.retry' | t }}
                      </button>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        <a routerLink="../../../overview" class="btn ghost" style="margin-top:1rem">{{
          'plan.tab.dashboard' | t
        }}</a>
      }
    </app-state>
  `,
  styles: `
    .no-top {
      margin-top: 0;
    }
    .small {
      font-size: 0.8rem;
    }
    .final {
      margin-bottom: 1rem;
      border: 2px solid var(--accent-soft);
    }
    .kpis {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(10rem, 1fr));
      gap: 0.7rem;
      margin: 0 0 1rem;
    }
    .kpis dt {
      color: var(--muted);
      font-size: 0.85rem;
    }
    .kpis dd {
      margin: 0.1rem 0;
      font-size: 1.6rem;
      font-weight: 700;
    }
  `,
})
export class SummaryComponent {
  readonly ctx = inject(PlanContext);
  private readonly api = inject(RegistrationApi);
  private readonly schedules = inject(ScheduleApi);
  private readonly router = inject(Router);
  private readonly ui = inject(UiService);
  private readonly i18n = inject(I18nService);
  readonly sessionId = input.required<string>();
  readonly summary = signal<RegistrationSummary | null>(null);
  readonly session = signal<RegistrationSession | null>(null);
  readonly finalSchedule = signal<SavedSchedule | null>(null);
  readonly loading = signal(true);
  readonly error = signal<ApiError | null>(null);

  constructor() {
    effect(() => {
      this.sessionId();
      this.load();
    });
  }

  load(): void {
    const id = Number(this.sessionId());
    this.loading.set(true);
    this.error.set(null);
    forkJoin({ summary: this.api.summary(id), session: this.api.get(id) }).subscribe({
      next: ({ summary, session }) => {
        this.summary.set(summary);
        this.session.set(session);
        this.loading.set(false);
        if (summary.finalScheduleId) {
          this.schedules
            .get(summary.finalScheduleId)
            .subscribe({ next: (f) => this.finalSchedule.set(f), error: () => undefined });
        }
      },
      error: (e: ApiError) => {
        this.error.set(e);
        this.loading.set(false);
      },
    });
  }

  retry(courseCode: string): void {
    const s = this.session();
    const item = s?.items.find((i) => i.courseCode === courseCode);
    if (!s || !item) {
      return;
    }
    this.api.retry(s.id, item.id).subscribe({
      next: () => void this.router.navigate(['/plans', this.ctx.planId(), 'register']),
      error: (e: ApiError) => this.ui.toast(errorText(e, this.i18n), 'error'),
    });
  }
}
