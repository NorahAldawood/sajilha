import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core';
import { TPipe } from '../../core/i18n/t.pipe';
import { Day, ScheduleSection } from '../../core/models';
import { toClock, weekOrder } from '../../core/time';

export interface CalendarBlock {
  key: string;
  day: Day;
  topPct: number;
  heightPct: number;
  code: string;
  section: string;
  time: string;
  location: string | null;
  colorIndex: number;
  dimmed: boolean;
}

export const COURSE_COLORS = 8;

@Component({
  selector: 'app-week-calendar',
  imports: [TPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './week-calendar.component.html',
  styleUrl: './week-calendar.component.css',
})
export class WeekCalendarComponent {
  readonly sections = input.required<ScheduleSection[]>();
  readonly workingDays = input.required<Day[]>();
  readonly compact = input(false);
  readonly dimmedCourses = input<number[]>([]);

  readonly mode = signal<'week' | 'day'>(
    typeof window !== 'undefined' && window.matchMedia?.('(max-width: 640px)').matches
      ? 'day'
      : 'week',
  );
  readonly selectedDay = signal<Day | null>(null);

  readonly days = computed(() => weekOrder(this.workingDays()));
  readonly visibleDays = computed(() => {
    if (this.mode() === 'week') {
      return this.days();
    }
    const day = this.selectedDay() ?? this.firstBusyDay();
    return [day];
  });

  readonly hours = computed(() => {
    let min = Infinity;
    let max = 0;
    for (const s of this.sections()) {
      for (const m of s.meetings) {
        min = Math.min(min, m.startMinute);
        max = Math.max(max, m.endMinute);
      }
    }
    const start = min === Infinity ? 8 : Math.floor(min / 60);
    let end = max === 0 ? 16 : Math.ceil(max / 60);
    end = Math.max(end, start + 4);
    return {
      start,
      end,
      labels: Array.from({ length: end - start }, (_, i) => toClock((start + i) * 60)),
    };
  });

  readonly blocks = computed<CalendarBlock[]>(() => {
    const { start, end } = this.hours();
    const range = (end - start) * 60;
    const colorOf = colorMap(this.sections());
    const dimmed = new Set(this.dimmedCourses());
    const result: CalendarBlock[] = [];
    for (const s of this.sections()) {
      for (const m of s.meetings) {
        result.push({
          key: `${s.sectionId}-${m.day}-${m.startMinute}`,
          day: m.day,
          topPct: ((m.startMinute - start * 60) / range) * 100,
          heightPct: ((m.endMinute - m.startMinute) / range) * 100,
          code: s.courseCode,
          section: s.sectionNumber,
          time: `${toClock(m.startMinute)}–${toClock(m.endMinute)}`,
          location: m.location,
          colorIndex: colorOf.get(s.courseId) ?? 0,
          dimmed: dimmed.has(s.courseId),
        });
      }
    }
    return result;
  });

  readonly unscheduled = computed(() => this.sections().filter((s) => s.meetings.length === 0));

  blocksFor(day: Day): CalendarBlock[] {
    return this.blocks().filter((b) => b.day === day);
  }

  setMode(mode: 'week' | 'day'): void {
    this.mode.set(mode);
  }

  pick(day: Day): void {
    this.selectedDay.set(day);
    this.mode.set('day');
  }

  private firstBusyDay(): Day {
    const busy = new Set(this.blocks().map((b) => b.day));
    return this.days().find((d) => busy.has(d)) ?? this.days()[0];
  }
}

export function colorMap(sections: ScheduleSection[]): Map<number, number> {
  const ids = [...new Set(sections.map((s) => s.courseId))].sort((a, b) => a - b);
  return new Map(ids.map((id, i) => [id, i % COURSE_COLORS]));
}
