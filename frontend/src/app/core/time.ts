import { ALL_DAYS, Day } from './models';

export function toClock(minutes: number | null | undefined): string {
  if (minutes === null || minutes === undefined) {
    return '';
  }
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

export function fromClock(value: string | null | undefined): number | null {
  if (!value) {
    return null;
  }
  const match = /^(\d{1,2}):(\d{2})$/.exec(value.trim());
  if (!match) {
    return null;
  }
  const h = Number(match[1]);
  const m = Number(match[2]);
  if (h > 24 || m > 59 || (h === 24 && m > 0)) {
    return null;
  }
  return h * 60 + m;
}

export function weekOrder(workingDays: Day[]): Day[] {
  const first: Day = workingDays.includes('SATURDAY')
    ? 'SATURDAY'
    : workingDays.includes('SUNDAY')
      ? 'SUNDAY'
      : 'MONDAY';
  const start = ALL_DAYS.indexOf(first);
  const ordered: Day[] = [];
  for (let i = 0; i < 7; i++) {
    const d = ALL_DAYS[(start + i) % 7];
    if (workingDays.includes(d)) {
      ordered.push(d);
    }
  }
  return ordered;
}

export function duration(minutes: number, hourLabel: string, minuteLabel: string): string {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  if (h === 0) {
    return `${m} ${minuteLabel}`;
  }
  return m === 0 ? `${h} ${hourLabel}` : `${h} ${hourLabel} ${m} ${minuteLabel}`;
}
