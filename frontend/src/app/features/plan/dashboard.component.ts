import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PlanApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError, PlanDashboard } from '../../core/models';
import { toClock } from '../../core/time';
import { StateComponent } from '../../shared/state/state.component';
import { WeekCalendarComponent } from '../../shared/week-calendar/week-calendar.component';
import { PlanContext } from './plan-context';

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, TPipe, StateComponent, WeekCalendarComponent],
  template: `
    <div class="page-head">
      <div>
        <h2 class="no-top title">{{ ctx.plan()?.name }}</h2>
        <p class="muted sub">
          {{ ctx.plan()?.university }} {{ ctx.plan()?.term }}
          <a routerLink="../settings">{{ 'common.edit' | t }}</a>
        </p>
      </div>
      <div class="row">
        <a class="btn outline" routerLink="../courses/new">{{ 'dash.addCourse' | t }}</a>
        <a class="btn primary" routerLink="../generate">{{ 'dash.goGenerate' | t }}</a>
      </div>
    </div>

    <app-state [loading]="loading()" [error]="error()" (retry)="load()">
      @if (data(); as d) {
        <dl class="stats">
          <div>
            <dt>{{ 'dash.kpiCourses' | t }}</dt>
            <dd>{{ d.courseCount }}</dd>
          </div>
          <div>
            <dt>{{ 'dash.kpiCredits' | t }}</dt>
            <dd>{{ d.totalCreditHours }}</dd>
          </div>
          <div>
            <dt>{{ 'dash.kpiSections' | t }}</dt>
            <dd>
              {{ d.openSections
              }}<small>{{ 'dash.kpiSectionsSub' | t: { closed: d.closedSections } }}</small>
            </dd>
          </div>
          <div>
            <dt>{{ 'dash.kpiFree' | t }}</dt>
            <dd>
              {{ freeDays() ?? '—' }}<small>{{ 'dash.kpiFreeSub' | t }}</small>
            </dd>
          </div>
        </dl>

        @if (d.activeSession) {
          <div class="alert info row between">
            <span
              ><strong>{{ 'dash.active' | t }}</strong> —
              {{
                'reg.progress'
                  | t
                    : {
                        done: d.activeSession.progress.registered,
                        total: d.activeSession.progress.total,
                        credits: d.activeSession.progress.registeredCredits,
                        planned: d.activeSession.progress.plannedCredits,
                      }
              }}</span
            >
            <a class="btn primary small" routerLink="../register">{{ 'dash.resume' | t }}</a>
          </div>
        }

        <div class="main-grid">
          <section class="card">
            <div class="row between card-head">
              <h3 class="card-title">{{ 'dash.weekly' | t }}</h3>
              @if (d.selectedSchedule) {
                <span class="pill gold">{{ 'dash.draft' | t }}</span>
              }
            </div>
            @if (d.selectedSchedule; as s) {
              <app-week-calendar [sections]="s.sections" [workingDays]="ctx.workingDays()" />
              <a class="btn small open" [routerLink]="['../saved', s.id]">{{ 'saved.open' | t }}</a>
            } @else if (!d.courseCount) {
              <p>{{ 'dash.next' | t }}</p>
              <a class="btn primary" routerLink="../courses">{{ 'dash.addCourses' | t }}</a>
            } @else {
              <p class="muted">{{ 'dash.noSelected' | t }}</p>
              <a class="btn primary" routerLink="../generate">{{ 'dash.goGenerate' | t }}</a>
            }
          </section>

          <div class="side-col">
            <section class="card">
              <h3 class="card-title">{{ 'dash.steps' | t }}</h3>
              <ol class="steps">
                @for (s of steps(); track s.key; let i = $index) {
                  <li [class.done]="s.done">
                    <span class="dot" aria-hidden="true">
                      @if (s.done) {
                        ✓
                      } @else {
                        {{ i + 1 }}
                      }
                    </span>
                    <a [routerLink]="s.link">{{ s.title | t }}</a>
                    <span class="sr-only">{{ s.done ? '✓' : '' }}</span>
                  </li>
                }
              </ol>
            </section>

            <section class="card">
              <div class="row between card-head">
                <h3 class="card-title">{{ 'dash.activePrefs' | t }}</h3>
                <a routerLink="../preferences" class="small">{{ 'common.edit' | t }}</a>
              </div>
              @if (prefs().length) {
                <dl class="prefs">
                  @for (p of prefs(); track p.label) {
                    <div>
                      <dt>{{ p.label | t }}</dt>
                      <dd>{{ p.value }}</dd>
                    </div>
                  }
                </dl>
              } @else {
                <p class="muted small no-margin">{{ 'dash.prefNone' | t }}</p>
              }
            </section>
          </div>
        </div>

        @if (d.lastCompletedSession; as r) {
          <section class="card result row between">
            <span
              ><strong>{{ 'dash.lastResult' | t }}:</strong> {{ 'summary.registered' | t }}
              {{ r.progress.registered }} · {{ 'summary.skipped' | t }} {{ r.progress.skipped }} ·
              {{ 'summary.alternatives' | t }} {{ r.alternativesUsed }}</span
            >
            <a class="btn small primary" [routerLink]="['../register', r.sessionId, 'summary']">{{
              'dash.viewSummary' | t
            }}</a>
          </section>
        }
      }
    </app-state>
  `,
  styles: `
    .title {
      margin-bottom: 0;
    }
    .sub {
      font-size: 0.78rem;
      color: var(--muted);
      display: block;
    }
    .no-top {
      margin-top: 0;
    }
    .small {
      font-size: 0.85rem;
    }
    .no-margin {
      margin: 0;
    }
    /* one strip of numbers, not four cards */
    .stats {
      display: grid;
      grid-template-columns: repeat(4, minmax(0, 1fr));
      margin: 0 0 1.4rem;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: var(--radius);
    }
    .stats div {
      padding: 0.9rem 1.1rem;
      border-inline-start: 1px solid var(--line);
    }
    .stats div:first-child {
      border-inline-start: 0;
    }
    .stats dt {
      color: var(--muted);
      font-size: 0.85rem;
    }
    .stats dd {
      margin: 0.1rem 0 0;
      font-size: 1.9rem;
      font-weight: 700;
      line-height: 1.2;
      color: var(--navy);
    }
    .stats small {
      display: block;
      font-size: 0.75rem;
      font-weight: 400;
      color: var(--muted);
    }
    @media (max-width: 700px) {
      .stats {
        grid-template-columns: 1fr 1fr;
      }
      .stats div:nth-child(3) {
        border-inline-start: 0;
      }
      .stats div:nth-child(n + 3) {
        border-top: 1px solid var(--line);
      }
    }
    .main-grid {
      display: grid;
      grid-template-columns: minmax(0, 1fr) 19rem;
      gap: 1rem;
      align-items: start;
      margin-bottom: 1rem;
    }
    .side-col {
      display: grid;
      gap: 1rem;
    }
    .card-head {
      margin-bottom: 0.6rem;
    }
    .card-head .card-title {
      margin: 0;
    }
    .open {
      margin-top: 0.8rem;
    }
    .steps {
      list-style: none;
      margin: 0;
      padding: 0;
      display: grid;
      gap: 0.7rem;
    }
    .steps li {
      display: flex;
      gap: 0.65rem;
      align-items: start;
    }
    .steps a {
      color: var(--ink);
      text-decoration: none;
      display: grid;
      font-size: 0.9rem;
    }
    .dot {
      display: grid;
      place-items: center;
      width: 1.45rem;
      height: 1.45rem;
      border-radius: 50%;
      flex: none;
      font-size: 0.75rem;
      font-weight: 700;
      background: var(--surface-2);
      color: var(--muted);
      border: 1px solid var(--line);
      margin-top: 0.1rem;
    }
    .done .dot {
      background: var(--success-bg);
      color: var(--success);
      border-color: var(--success-line);
    }
    .prefs {
      margin: 0;
      display: grid;
      gap: 0.55rem;
    }
    .prefs div {
      display: flex;
      justify-content: space-between;
      gap: 0.6rem;
      font-size: 0.88rem;
    }
    .prefs dt {
      color: var(--muted);
    }
    .prefs dd {
      margin: 0;
      font-weight: 700;
      text-align: end;
    }
    .result {
      margin-bottom: 1rem;
    }
    @media (max-width: 1100px) {
      .main-grid {
        grid-template-columns: 1fr;
      }
    }
  `,
})
export class DashboardComponent {
  readonly ctx = inject(PlanContext);
  private readonly api = inject(PlanApi);
  private readonly i18n = inject(I18nService);
  readonly data = signal<PlanDashboard | null>(null);
  readonly loading = signal(true);
  readonly error = signal<ApiError | null>(null);

  readonly freeDays = computed(() => {
    const s = this.data()?.selectedSchedule;
    return s ? Math.max(0, this.ctx.workingDays().length - s.stats.daysUsed.length) : null;
  });

  readonly prefs = computed(() => {
    const p = this.ctx.plan()?.preferences;
    if (!p) {
      return [];
    }
    const out: { label: string; value: string }[] = [];
    if (p.daysOff.length) {
      out.push({
        label: 'dash.prefDaysOff',
        value: p.daysOff.map((d) => this.i18n.t(`day.${d}`)).join('، '),
      });
    }
    if (p.preferredStart !== null) {
      out.push({ label: 'dash.prefStart', value: toClock(p.preferredStart) });
    }
    if (p.preferredEnd !== null) {
      out.push({ label: 'dash.prefEnd', value: toClock(p.preferredEnd) });
    }
    return out;
  });

  readonly steps = computed(() => {
    const d = this.data();
    return [
      { key: 1, title: 'dash.step1', done: (d?.courseCount ?? 0) > 0, link: '../courses' },
      { key: 2, title: 'dash.step2', done: this.prefs().length > 0, link: '../preferences' },
      { key: 3, title: 'dash.step3', done: !!d?.selectedSchedule, link: '../generate' },
      { key: 4, title: 'dash.step4', done: !!d?.lastCompletedSession, link: '../register' },
    ];
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.dashboard(this.ctx.planId()).subscribe({
      next: (d) => {
        this.data.set(d);
        this.loading.set(false);
      },
      error: (e: ApiError) => {
        this.error.set(e);
        this.loading.set(false);
      },
    });
  }
}
