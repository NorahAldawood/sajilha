import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CourseApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError, Course, Section } from '../../core/models';
import { toClock } from '../../core/time';
import { UiService } from '../../core/ui/ui.service';
import { StateComponent, errorText } from '../../shared/state/state.component';
import { PlanContext } from '../plan/plan-context';

@Component({
  selector: 'app-courses',
  imports: [RouterLink, TPipe, StateComponent],
  template: `
    <div class="page-head">
      <h2 class="no-top">{{ 'courses.title' | t }}</h2>
      <div class="row">
        <a routerLink="import" class="btn">{{ 'courses.import' | t }}</a>
        <a routerLink="new" class="btn primary" data-testid="add-course">{{ 'courses.add' | t }}</a>
      </div>
    </div>
    <app-state
      [loading]="loading()"
      [error]="error()"
      [empty]="!courses().length"
      [emptyText]="'courses.empty' | t"
      (retry)="load()"
    >
      <div class="list">
        @for (c of courses(); track c.id) {
          <article class="card" [class.excluded]="!c.included">
            <div class="row between">
              <div>
                <label class="include">
                  <input
                    type="checkbox"
                    [checked]="c.included"
                    (change)="setIncluded(c, !c.included)"
                    data-testid="include-course"
                  />
                  {{ (c.included ? 'courses.include' : 'courses.excluded') | t }}
                </label>
                <h3 class="no-top">
                  {{ c.code }} <span class="muted">· {{ c.name }}</span>
                </h3>
                <span class="pill">{{ c.creditHours }} {{ 'common.credits' | t }}</span>
                <span class="pill">{{ 'courses.sections' | t: { n: c.sections.length } }}</span>
              </div>
              <div class="row">
                <a [routerLink]="[c.id]" class="btn small">{{ 'common.edit' | t }}</a>
                <button type="button" class="btn small ghost" (click)="remove(c)">
                  {{ 'common.delete' | t }}
                </button>
              </div>
            </div>
            <ul class="sections">
              @for (s of c.sections; track s.id) {
                <li>
                  <strong>{{ s.sectionNumber }}</strong>
                  <bdi dir="ltr" class="mono">{{ s.crn || '—' }}</bdi>
                  <span class="muted">
                    @for (m of s.meetings; track $index) {
                      {{ 'dayShort.' + m.day | t }}
                      <bdi dir="ltr">{{ clock(m.startMinute) }}–{{ clock(m.endMinute) }}</bdi
                      >&nbsp;
                    }
                  </span>
                  <button
                    type="button"
                    class="pill toggle"
                    [class.ok]="s.status === 'OPEN'"
                    [class.bad]="s.status === 'CLOSED'"
                    (click)="toggle(c, s)"
                    [attr.aria-pressed]="s.status === 'OPEN'"
                  >
                    {{ (s.status === 'OPEN' ? 'common.open' : 'common.closed') | t }}
                  </button>
                </li>
              }
            </ul>
          </article>
        }
      </div>
      <div class="row next">
        <a routerLink="../preferences" class="btn primary">{{ 'plan.tab.preferences' | t }} →</a>
      </div>
    </app-state>
  `,
  styles: `
    .no-top {
      margin: 0 0 0.3rem;
    }
    .list {
      display: grid;
      gap: 0.8rem;
    }
    .sections {
      list-style: none;
      padding: 0;
      margin: 0.7rem 0 0;
      display: grid;
      gap: 0.3rem;
    }
    .sections li {
      display: flex;
      flex-wrap: wrap;
      gap: 0.7rem;
      align-items: center;
      font-size: 0.9rem;
      border-top: 1px solid var(--line);
      padding-top: 0.35rem;
    }
    .toggle {
      cursor: pointer;
    }
    .include {
      display: inline-flex;
      align-items: center;
      gap: 0.4rem;
      font-size: 0.85rem;
      font-weight: 700;
      color: var(--accent);
      margin-bottom: 0.3rem;
      cursor: pointer;
    }
    .include input {
      width: 1.1rem;
      height: 1.1rem;
      accent-color: var(--accent);
    }
    .excluded {
      opacity: 0.72;
      border-style: dashed;
    }
    .excluded .include {
      color: var(--muted);
    }
    .next {
      margin-top: 1rem;
      justify-content: flex-end;
    }
  `,
})
export class CoursesComponent {
  private readonly ctx = inject(PlanContext);
  private readonly api = inject(CourseApi);
  private readonly ui = inject(UiService);
  private readonly i18n = inject(I18nService);
  readonly courses = signal<Course[]>([]);
  readonly loading = signal(true);
  readonly error = signal<ApiError | null>(null);

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.list(this.ctx.planId()).subscribe({
      next: (c) => {
        this.courses.set(c);
        this.loading.set(false);
      },
      error: (e: ApiError) => {
        this.error.set(e);
        this.loading.set(false);
      },
    });
  }

  clock(minute: number): string {
    return toClock(minute);
  }

  toggle(course: Course, s: Section): void {
    const next = s.status === 'OPEN' ? 'CLOSED' : 'OPEN';
    this.api.setSectionStatus(s.id!, next).subscribe({
      next: () =>
        this.courses.update((list) =>
          list.map((c) =>
            c.id !== course.id
              ? c
              : {
                  ...c,
                  sections: c.sections.map((x) => (x.id === s.id ? { ...x, status: next } : x)),
                },
          ),
        ),
      error: (e: ApiError) => this.ui.toast(errorText(e, this.i18n), 'error'),
    });
  }

  setIncluded(course: Course, included: boolean): void {
    this.api.setIncluded(course.id, included).subscribe({
      next: (updated) =>
        this.courses.update((list) => list.map((c) => (c.id === updated.id ? updated : c))),
      error: (e: ApiError) => this.ui.toast(errorText(e, this.i18n), 'error'),
    });
  }

  async remove(c: Course): Promise<void> {
    const ok = await this.ui.confirm(
      this.i18n.t('common.delete'),
      this.i18n.t('courses.deleteConfirm', { code: c.code }),
      this.i18n.t('common.delete'),
      true,
    );
    if (ok) {
      this.api.delete(c.id).subscribe({
        next: () => {
          this.courses.update((list) => list.filter((x) => x.id !== c.id));
          this.ctx.reload();
        },
        error: (e: ApiError) => this.ui.toast(errorText(e, this.i18n), 'error'),
      });
    }
  }
}
