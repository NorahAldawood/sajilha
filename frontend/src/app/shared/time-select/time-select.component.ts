import {
  ChangeDetectionStrategy,
  Component,
  computed,
  forwardRef,
  inject,
  input,
  signal,
} from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { I18nService } from '../../core/i18n/i18n.service';

export const PICKER_HOURS = Array.from({ length: 18 }, (_, i) => i + 6);
const MINUTE_STEP = 5;

export function hourLabel(h: number, lang: 'ar' | 'en'): string {
  const h12 = h % 12 === 0 ? 12 : h % 12;
  if (lang === 'ar') {
    return `${h12} ${h < 12 ? 'ص' : 'م'}`;
  }
  return `${h12} ${h < 12 ? 'AM' : 'PM'}`;
}

@Component({
  selector: 'app-time-select',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [
    { provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => TimeSelectComponent), multi: true },
  ],
  template: `
    <span class="ts" dir="ltr">
      <select
        class="h"
        [attr.aria-label]="label()"
        [disabled]="disabled()"
        (change)="pickHour($any($event.target).value)"
        (blur)="touched()"
      >
        <option value="" [selected]="hour() === ''" [disabled]="!optional()">
          {{ optional() ? '—' : label() }}
        </option>
        @for (h of hours; track h) {
          <option [value]="h" [selected]="hour() === '' + h">{{ hourText(h) }}</option>
        }
      </select>
      <span class="colon" aria-hidden="true">:</span>
      <select
        class="m"
        [attr.aria-label]="minuteLabel()"
        [disabled]="disabled() || hour() === ''"
        (change)="pickMinute($any($event.target).value)"
        (blur)="touched()"
      >
        @for (m of minutes(); track m) {
          <option [value]="m" [selected]="minute() === m">{{ m }}</option>
        }
      </select>
    </span>
  `,
  styles: `
    :host {
      display: inline-block;
    }
    .ts {
      display: inline-flex;
      align-items: center;
      gap: 0.25rem;
    }
    select {
      width: auto;
      min-width: 0;
      padding-inline: 0.5rem 1.6rem;
    }
    .h {
      min-width: 5.2rem;
    }
    .colon {
      font-weight: 700;
      color: var(--muted);
    }
  `,
})
export class TimeSelectComponent implements ControlValueAccessor {
  private readonly i18n = inject(I18nService);

  readonly label = input.required<string>();
  readonly optional = input(false);

  readonly hours = PICKER_HOURS;
  readonly hour = signal('');
  readonly minute = signal('00');
  readonly disabled = signal(false);

  readonly minuteLabel = computed(() => this.i18n.t('time.minutesOf', { label: this.label() }));
  readonly minutes = computed(() => {
    const list = Array.from({ length: 60 / MINUTE_STEP }, (_, i) =>
      String(i * MINUTE_STEP).padStart(2, '0'),
    );
    return list.includes(this.minute()) ? list : [...list, this.minute()].sort();
  });

  private onChange: (v: string) => void = () => undefined;
  private onTouched: () => void = () => undefined;

  hourText(h: number): string {
    return hourLabel(h, this.i18n.lang());
  }

  writeValue(value: string | null): void {
    const match = /^(\d{1,2}):(\d{2})$/.exec(value ?? '');
    if (!match) {
      this.hour.set('');
      this.minute.set('00');
      return;
    }
    this.hour.set(String(Number(match[1])));
    this.minute.set(match[2]);
  }

  registerOnChange(fn: (v: string) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(disabled: boolean): void {
    this.disabled.set(disabled);
  }

  pickHour(h: string): void {
    this.hour.set(h);
    this.emit();
  }

  pickMinute(m: string): void {
    this.minute.set(m);
    this.emit();
  }

  touched(): void {
    this.onTouched();
  }

  private emit(): void {
    const h = this.hour();
    this.onChange(h === '' ? '' : `${h.padStart(2, '0')}:${this.minute()}`);
  }
}
