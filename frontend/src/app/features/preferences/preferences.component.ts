import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { catchError, debounceTime, of, switchMap, tap } from 'rxjs';
import { PlanApi, ScheduleApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError, Day, Preferences, PreviewResponse } from '../../core/models';
import { fromClock, toClock, weekOrder } from '../../core/time';
import { UiService } from '../../core/ui/ui.service';
import { FieldErrorComponent } from '../../shared/field-error/field-error.component';
import { TimeSelectComponent } from '../../shared/time-select/time-select.component';
import { errorText } from '../../shared/state/state.component';
import { timeOrderValidator, timeValidator } from '../../shared/validators';
import { PlanContext } from '../plan/plan-context';

@Component({
  selector: 'app-preferences',
  imports: [ReactiveFormsModule, TPipe, FieldErrorComponent, TimeSelectComponent],
  templateUrl: './preferences.component.html',
  styles: `
    .counter {
      position: sticky;
      top: 4rem;
      z-index: 5;
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 1rem;
      flex-wrap: wrap;
    }
    .count {
      font-size: 1.25rem;
      font-weight: 700;
    }
    .count.zero {
      color: var(--danger);
    }
    .times {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(10rem, 1fr));
      gap: 0.8rem;
    }
  `,
})
export class PreferencesComponent {
  readonly ctx = inject(PlanContext);
  private readonly plans = inject(PlanApi);
  private readonly schedules = inject(ScheduleApi);
  private readonly router = inject(Router);
  private readonly ui = inject(UiService);
  readonly i18n = inject(I18nService);

  readonly days: Day[] = weekOrder(this.ctx.workingDays());
  readonly preview = signal<PreviewResponse | null>(null);
  readonly counting = signal(false);
  readonly busy = signal(false);
  readonly submitted = signal(false);
  readonly error = signal<string | null>(null);

  readonly form = inject(FormBuilder).nonNullable.group(
    {
      from: ['', timeValidator],
      to: ['', timeValidator],
      strictTimeWindow: [false],
      daysOff: [[] as Day[]],
    },
    { validators: timeOrderValidator('from', 'to') },
  );

  constructor() {
    const p = this.ctx.plan()!.preferences;
    this.form.setValue({
      from: p.preferredStart === null ? '' : toClock(p.preferredStart),
      to: p.preferredEnd === null ? '' : toClock(p.preferredEnd),
      strictTimeWindow: p.strictTimeWindow,
      daysOff: p.daysOff,
    });

    this.form.valueChanges
      .pipe(
        debounceTime(400),
        tap(() => this.counting.set(true)),
        switchMap(() =>
          this.form.valid
            ? this.schedules
                .preview(this.ctx.planId(), this.value())
                .pipe(catchError(() => of(null)))
            : of(null),
        ),
        takeUntilDestroyed(inject(DestroyRef)),
      )
      .subscribe((r) => {
        this.preview.set(r);
        this.counting.set(false);
      });
    this.counting.set(true);
    this.schedules.preview(this.ctx.planId(), this.value()).subscribe({
      next: (r) => {
        this.preview.set(r);
        this.counting.set(false);
      },
      error: () => this.counting.set(false),
    });
  }

  isOff(d: Day): boolean {
    return this.form.controls.daysOff.value.includes(d);
  }

  toggleDay(d: Day): void {
    const c = this.form.controls.daysOff;
    c.setValue(this.isOff(d) ? c.value.filter((x) => x !== d) : [...c.value, d]);
  }

  value(): Preferences {
    const v = this.form.getRawValue();
    return {
      preferredStart: fromClock(v.from),
      preferredEnd: fromClock(v.to),
      daysOff: v.daysOff,
      strictTimeWindow: v.strictTimeWindow,
    };
  }

  save(): void {
    this.submitted.set(true);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.plans.savePreferences(this.ctx.planId(), this.value()).subscribe({
      next: (prefs) => {
        const plan = this.ctx.plan()!;
        this.ctx.plan.set({ ...plan, preferences: prefs });
        this.ui.toast(this.i18n.t('prefs.saved'));
        void this.router.navigate(['/plans', plan.id, 'generate']);
      },
      error: (e: ApiError) => {
        this.error.set(errorText(e, this.i18n));
        this.busy.set(false);
      },
    });
  }
}
