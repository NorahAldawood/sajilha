import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { CourseApi, ScheduleApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError, Course, GenerateResponse, GeneratedSchedule } from '../../core/models';
import { UiService } from '../../core/ui/ui.service';
import { CoursePickerComponent } from '../../shared/course-picker/course-picker.component';
import { ScoreComponent } from '../../shared/score/score.component';
import { StateComponent, errorText } from '../../shared/state/state.component';
import { StatsComponent } from '../../shared/stats/stats.component';
import { WeekCalendarComponent } from '../../shared/week-calendar/week-calendar.component';
import { PlanContext } from '../plan/plan-context';

type SortKey = 'score' | 'gaps' | 'days' | 'earliest';
const PAGE = 6;

@Component({
  selector: 'app-generate',
  imports: [
    RouterLink,
    TPipe,
    StateComponent,
    StatsComponent,
    ScoreComponent,
    WeekCalendarComponent,
    CoursePickerComponent,
  ],
  templateUrl: './generate.component.html',
  styleUrl: './generate.component.css',
})
export class GenerateComponent {
  readonly ctx = inject(PlanContext);
  private readonly api = inject(ScheduleApi);
  private readonly courseApi = inject(CourseApi);
  private readonly router = inject(Router);
  private readonly ui = inject(UiService);
  readonly i18n = inject(I18nService);

  readonly result = signal<GenerateResponse | null>(null);
  readonly loading = signal(true);
  readonly error = signal<ApiError | null>(null);
  readonly sort = signal<SortKey>('score');
  readonly visible = signal(PAGE);
  readonly compareSet = signal<string[]>([]);
  readonly comparing = signal(false);
  readonly expanded = signal<string | null>(null);
  readonly selectedSignature = signal<string | null>(null);
  readonly busy = signal(false);
  readonly courses = signal<Course[]>([]);
  readonly toggling = signal(false);
  private request = 0;

  readonly sorted = computed(() => {
    const list = [...(this.result()?.schedules ?? [])];
    const key = this.sort();
    const by: Record<SortKey, (a: GeneratedSchedule, b: GeneratedSchedule) => number> = {
      score: (a, b) => a.rank - b.rank,
      gaps: (a, b) => a.stats.totalGapMinutes - b.stats.totalGapMinutes || a.rank - b.rank,
      days: (a, b) => a.stats.daysUsed.length - b.stats.daysUsed.length || a.rank - b.rank,
      earliest: (a, b) =>
        (b.stats.earliestStart ?? 0) - (a.stats.earliestStart ?? 0) || a.rank - b.rank,
    };
    return list.sort(by[key]);
  });
  readonly shown = computed(() => this.sorted().slice(0, this.visible()));
  readonly compared = computed(() =>
    this.sorted().filter((s) => this.compareSet().includes(s.signature)),
  );

  constructor() {
    this.courseApi
      .list(this.ctx.planId())
      .subscribe({ next: (c) => this.courses.set(c), error: () => undefined });
    this.run();
  }

  run(): void {
    const token = ++this.request;
    this.loading.set(true);
    this.error.set(null);
    this.api.generate(this.ctx.planId(), 50).subscribe({
      next: (r) => {
        if (token !== this.request) {
          return;
        }
        this.result.set(r);
        this.visible.set(PAGE);
        this.compareSet.set([]);
        this.loading.set(false);
      },
      error: (e: ApiError) => {
        if (token !== this.request) {
          return;
        }
        this.error.set(e);
        this.loading.set(false);
      },
    });
  }

  toggleCourse(change: { course: Course; included: boolean }): void {
    this.toggling.set(true);
    this.courseApi.setIncluded(change.course.id, change.included).subscribe({
      next: (updated) => {
        this.courses.update((list) => list.map((c) => (c.id === updated.id ? updated : c)));
        this.toggling.set(false);
        this.run();
      },
      error: (e: ApiError) => {
        this.toggling.set(false);
        this.ui.toast(errorText(e, this.i18n), 'error');
      },
    });
  }

  toggleCompare(s: GeneratedSchedule): void {
    this.compareSet.update((set) =>
      set.includes(s.signature)
        ? set.filter((x) => x !== s.signature)
        : set.length >= 3
          ? set
          : [...set, s.signature],
    );
  }

  toggleWhy(s: GeneratedSchedule): void {
    this.expanded.update((cur) => (cur === s.signature ? null : s.signature));
  }

  keep(s: GeneratedSchedule, select: boolean): void {
    this.busy.set(true);
    const label = `${this.i18n.t('gen.rank', { rank: s.rank })} · ${s.score.total}/100`;
    this.api
      .save(
        this.ctx.planId(),
        label,
        s.sections.map((x) => x.sectionId),
        select,
      )
      .subscribe({
        next: (saved) => {
          this.busy.set(false);
          if (select) {
            this.selectedSignature.set(s.signature);
            this.ui.toast(this.i18n.t('gen.selectedToast'));
            void this.router.navigate(['/plans', this.ctx.planId(), 'saved', saved.id]);
          } else {
            this.ui.toast(this.i18n.t('gen.savedToast'));
          }
        },
        error: (e: ApiError) => {
          this.busy.set(false);
          this.ui.toast(errorText(e, this.i18n), 'error');
        },
      });
  }
}
