import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { CourseApi, ScheduleApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError, Course, ScheduleSection, Section } from '../../core/models';
import { toClock } from '../../core/time';
import { UiService } from '../../core/ui/ui.service';
import { StateComponent, errorText } from '../../shared/state/state.component';
import { WeekCalendarComponent } from '../../shared/week-calendar/week-calendar.component';
import { PlanContext } from '../plan/plan-context';

interface Picks {
  picked: number | null;
  backups: number[];
}

export function clashes(a: Section, b: Section): boolean {
  return a.meetings.some((m) =>
    b.meetings.some(
      (n) => m.day === n.day && m.startMinute < n.endMinute && n.startMinute < m.endMinute,
    ),
  );
}

@Component({
  selector: 'app-builder',
  imports: [RouterLink, TPipe, StateComponent, WeekCalendarComponent],
  templateUrl: './builder.component.html',
  styleUrl: './builder.component.css',
})
export class BuilderComponent {
  readonly ctx = inject(PlanContext);
  private readonly courseApi = inject(CourseApi);
  private readonly scheduleApi = inject(ScheduleApi);
  private readonly ui = inject(UiService);
  private readonly router = inject(Router);
  readonly i18n = inject(I18nService);

  readonly loading = signal(true);
  readonly error = signal<ApiError | null>(null);
  readonly courses = signal<Course[]>([]);
  readonly picks = signal<Record<number, Picks>>({});
  readonly hover = signal<{ courseId: number; sectionId: number } | null>(null);
  readonly saving = signal(false);

  constructor() {
    this.courseApi.list(this.ctx.planId()).subscribe({
      next: (list) => {
        const included = list.filter((c) => c.included);
        this.courses.set(included);
        const p: Record<number, Picks> = {};
        for (const c of included) {
          const ranked = c.sections.filter((s) => s.pickRank != null);
          p[c.id] = {
            picked: ranked.find((s) => s.pickRank === 0)?.id ?? null,
            backups: ranked
              .filter((s) => s.pickRank! > 0)
              .sort((a, b) => a.pickRank! - b.pickRank!)
              .map((s) => s.id!),
          };
        }
        this.picks.set(p);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(e.error ?? e);
        this.loading.set(false);
      },
    });
  }

  private shownFor(courseId: number): number | null {
    const h = this.hover();
    return h && h.courseId === courseId ? h.sectionId : (this.picks()[courseId]?.picked ?? null);
  }

  readonly week = computed<ScheduleSection[]>(() => {
    this.hover();
    const out: ScheduleSection[] = [];
    for (const c of this.courses()) {
      const id = this.shownFor(c.id);
      const s = c.sections.find((x) => x.id === id);
      if (s) {
        out.push({
          sectionId: s.id!,
          courseId: c.id,
          courseCode: c.code,
          courseName: c.name,
          creditHours: c.creditHours,
          sectionNumber: s.sectionNumber,
          crn: s.crn,
          instructor: s.instructor,
          status: s.status,
          meetings: s.meetings,
        });
      }
    }
    return out;
  });

  private readonly pickedSections = computed(() => {
    const p = this.picks();
    return this.courses().flatMap((c) => {
      const s = c.sections.find((x) => x.id === p[c.id]?.picked);
      return s ? [{ course: c, section: s }] : [];
    });
  });

  clashWith(course: Course, section: Section): string[] {
    return this.pickedSections()
      .filter((x) => x.course.id !== course.id && clashes(section, x.section))
      .map((x) => x.course.code);
  }

  readonly clashPairs = computed(() => {
    const list = this.pickedSections();
    const pairs: string[] = [];
    for (let i = 0; i < list.length; i++) {
      for (let j = i + 1; j < list.length; j++) {
        if (clashes(list[i].section, list[j].section)) {
          pairs.push(`${list[i].course.code} ↔ ${list[j].course.code}`);
        }
      }
    }
    return pairs;
  });

  readonly pickedCount = computed(() => this.pickedSections().length);
  readonly credits = computed(() =>
    this.pickedSections().reduce((n, x) => n + x.course.creditHours, 0),
  );
  readonly ready = computed(
    () =>
      this.courses().length > 0 &&
      this.pickedCount() === this.courses().length &&
      this.clashPairs().length === 0,
  );

  isPicked(c: Course, s: Section): boolean {
    return this.picks()[c.id]?.picked === s.id;
  }

  backupRank(c: Course, s: Section): number {
    return (this.picks()[c.id]?.backups.indexOf(s.id!) ?? -1) + 1;
  }

  time(s: Section): string {
    return s.meetings
      .map(
        (m) =>
          `${this.i18n.t(`dayShort.${m.day}`)} \u2066${toClock(m.startMinute)}–${toClock(m.endMinute)}\u2069`,
      )
      .join(' · ');
  }

  pick(c: Course, s: Section): void {
    const cur = this.picks()[c.id];
    const picked = cur.picked === s.id ? null : s.id!;
    this.store(c, { picked, backups: cur.backups.filter((b) => b !== picked) });
  }

  toggleBackup(c: Course, s: Section): void {
    const cur = this.picks()[c.id];
    const has = cur.backups.includes(s.id!);
    this.store(c, {
      picked: cur.picked === s.id ? null : cur.picked,
      backups: has ? cur.backups.filter((b) => b !== s.id) : [...cur.backups, s.id!],
    });
  }

  private store(c: Course, next: Picks): void {
    const before = this.picks()[c.id];
    this.picks.update((p) => ({ ...p, [c.id]: next }));
    this.courseApi.setPicks(c.id, next.picked, next.backups).subscribe({
      error: (e) => {
        this.picks.update((p) => ({ ...p, [c.id]: before }));
        this.ui.toast(errorText(e.error ?? e, this.i18n), 'error');
      },
    });
  }

  useSchedule(): void {
    const ids = this.pickedSections().map((x) => x.section.id!);
    this.saving.set(true);
    this.scheduleApi.save(this.ctx.planId(), this.i18n.t('builder.label'), ids, true).subscribe({
      next: () => {
        this.saving.set(false);
        this.ui.toast(this.i18n.t('builder.used'));
        this.router.navigate(['/plans', this.ctx.planId(), 'register']);
      },
      error: (e) => {
        this.saving.set(false);
        this.ui.toast(errorText(e.error ?? e, this.i18n), 'error');
      },
    });
  }
}
