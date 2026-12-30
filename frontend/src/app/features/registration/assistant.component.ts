import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { RegistrationApi, ScheduleApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import {
  Alternatives,
  ApiError,
  Candidate,
  RegistrationItem,
  RegistrationSession,
  SavedSchedule,
  ScheduleSection,
} from '../../core/models';
import { toClock } from '../../core/time';
import { UiService } from '../../core/ui/ui.service';
import { StateComponent, errorText } from '../../shared/state/state.component';
import { WeekCalendarComponent } from '../../shared/week-calendar/week-calendar.component';
import { PlanContext } from '../plan/plan-context';

@Component({
  selector: 'app-assistant',
  imports: [RouterLink, TPipe, StateComponent, WeekCalendarComponent],
  templateUrl: './assistant.component.html',
  styleUrl: './assistant.component.css',
})
export class AssistantComponent {
  readonly ctx = inject(PlanContext);
  private readonly api = inject(RegistrationApi);
  private readonly schedules = inject(ScheduleApi);
  private readonly router = inject(Router);
  private readonly ui = inject(UiService);
  readonly i18n = inject(I18nService);

  readonly session = signal<RegistrationSession | null>(null);
  readonly saved = signal<SavedSchedule[]>([]);
  readonly alternatives = signal<Alternatives | null>(null);
  readonly preview = signal<Candidate | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly error = signal<ApiError | null>(null);
  readonly copied = signal<'crn' | 'code' | null>(null);

  readonly registeredItems = computed(() =>
    (this.session()?.items ?? []).filter((i) => i.status === 'REGISTERED'),
  );

  readonly current = computed<RegistrationItem | null>(() => {
    const s = this.session();
    return s?.items.find((i) => i.id === s.currentItemId) ?? null;
  });
  readonly selected = computed(
    () => this.saved().find((s) => s.selected && s.kind === 'PLANNED') ?? null,
  );
  readonly progressPct = computed(() => {
    const p = this.session()?.progress;
    return p && p.total ? Math.round(((p.registered + p.skipped) / p.total) * 100) : 0;
  });

  readonly impactSections = computed<ScheduleSection[]>(() => {
    const s = this.session();
    const c = this.preview();
    const cur = this.current();
    if (!s || !c || !cur) {
      return [];
    }
    const list: ScheduleSection[] = [];
    for (const item of s.items) {
      if (item.id === cur.id) {
        list.push(c.section);
      } else if (
        item.status === 'REGISTERED' ||
        item.status === 'PENDING' ||
        item.status === 'NEEDS_ALTERNATIVE'
      ) {
        list.push(asSection(item));
      }
    }
    return list;
  });
  readonly impactDimmed = computed(() => {
    const c = this.preview();
    const s = this.session();
    if (!c || !s) {
      return [];
    }
    return s.items
      .filter((i) => c.affectedCourses.includes(i.courseCode))
      .map((i) => i.courseId ?? -i.id);
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.active(this.ctx.planId()).subscribe({
      next: (s) => {
        this.session.set(s);
        if (!s) {
          this.schedules.list(this.ctx.planId()).subscribe({
            next: (list) => {
              this.saved.set(list);
              this.loading.set(false);
            },
            error: (e: ApiError) => {
              this.error.set(e);
              this.loading.set(false);
            },
          });
        } else {
          this.loading.set(false);
          this.loadAlternativesIfNeeded();
        }
      },
      error: (e: ApiError) => {
        this.error.set(e);
        this.loading.set(false);
      },
    });
  }

  start(scheduleId: number): void {
    this.act(this.api.start(scheduleId));
  }

  registered(): void {
    const s = this.session();
    const item = this.current();
    if (s && item) {
      this.act(this.api.registered(s.id, item.id));
    }
  }

  unavailable(): void {
    const s = this.session();
    const item = this.current();
    if (!s || !item) {
      return;
    }
    this.busy.set(true);
    this.api.unavailable(s.id, item.id).subscribe({
      next: (alt) => {
        this.showAlternatives(alt);
        this.session.update(
          (cur) =>
            cur && {
              ...cur,
              items: cur.items.map((i) =>
                i.id === item.id ? { ...i, status: 'NEEDS_ALTERNATIVE' } : i,
              ),
            },
        );
        this.busy.set(false);
      },
      error: (e: ApiError) => this.fail(e),
    });
  }

  accept(candidate: Candidate): void {
    const s = this.session();
    const item = this.current();
    if (s && item) {
      this.act(this.api.accept(s.id, item.id, candidate.section.sectionId));
    }
  }

  skip(): void {
    const s = this.session();
    const item = this.current();
    if (s && item) {
      this.act(this.api.skip(s.id, item.id));
    }
  }

  finish(): void {
    const s = this.session();
    if (!s) {
      return;
    }
    this.busy.set(true);
    this.api.complete(s.id).subscribe({
      next: () =>
        void this.router.navigate(['/plans', this.ctx.planId(), 'register', s.id, 'summary']),
      error: (e: ApiError) => this.fail(e),
    });
  }

  async abandon(): Promise<void> {
    const s = this.session();
    if (
      !s ||
      !(await this.ui.confirm(
        this.i18n.t('reg.abandon'),
        this.i18n.t('reg.abandonConfirm'),
        this.i18n.t('common.confirm'),
        true,
      ))
    ) {
      return;
    }
    this.api
      .abandon(s.id)
      .subscribe({ next: () => this.load(), error: (e: ApiError) => this.fail(e) });
  }

  async copy(value: string | null, what: 'crn' | 'code'): Promise<void> {
    if (!value) {
      return;
    }
    try {
      await navigator.clipboard.writeText(value);
    } catch {}
    this.copied.set(what);
    setTimeout(() => this.copied.set(null), 2000);
  }

  position(item: RegistrationItem): number {
    return (this.session()?.items.findIndex((i) => i.id === item.id) ?? 0) + 1;
  }

  uniqueTimes(item: RegistrationItem): string[] {
    return [
      ...new Set(item.meetings.map((m) => `${toClock(m.startMinute)}–${toClock(m.endMinute)}`)),
    ];
  }

  clock(minute: number): string {
    return toClock(minute);
  }

  private act(call: Observable<RegistrationSession>): void {
    this.busy.set(true);
    this.alternatives.set(null);
    this.preview.set(null);
    call.subscribe({
      next: (s) => {
        this.session.set(s);
        this.busy.set(false);
        this.loadAlternativesIfNeeded();
      },
      error: (e: ApiError) => this.fail(e),
    });
  }

  private loadAlternativesIfNeeded(): void {
    const s = this.session();
    const item = this.current();
    if (s && item?.status === 'NEEDS_ALTERNATIVE') {
      this.api
        .alternatives(s.id, item.id)
        .subscribe({ next: (alt) => this.showAlternatives(alt), error: () => undefined });
    }
  }

  private showAlternatives(alt: Alternatives): void {
    this.alternatives.set(alt);
    this.preview.set(alt.recommended);
  }

  private fail(e: ApiError): void {
    this.busy.set(false);
    this.ui.toast(errorText(e, this.i18n), 'error');
    if (e.status === 409) {
      this.load();
    }
  }
}

function asSection(item: RegistrationItem): ScheduleSection {
  return {
    sectionId: item.finalSectionId ?? item.plannedSectionId ?? -item.id,
    courseId: item.courseId ?? -item.id,
    courseCode: item.courseCode,
    courseName: item.courseName,
    creditHours: item.creditHours,
    sectionNumber: item.finalSectionNumber ?? item.plannedSectionNumber ?? '',
    crn: item.finalCrn ?? item.plannedCrn,
    instructor: null,
    status: 'OPEN',
    meetings: item.meetings,
  };
}
