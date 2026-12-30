import { Component, effect, inject, input, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TPipe } from '../../core/i18n/t.pipe';
import { ALL_DAYS, ApiError, Day, Plan, PlanRequest } from '../../core/models';
import { FieldErrorComponent } from '../../shared/field-error/field-error.component';
import { applyServerErrors, nonEmptyArray } from '../../shared/validators';

@Component({
  selector: 'app-plan-form',
  imports: [ReactiveFormsModule, TPipe, FieldErrorComponent],
  template: `
    <form class="form" [formGroup]="form" (ngSubmit)="submit()" novalidate>
      <div class="grid-2">
        <div class="field">
          <label for="pname">{{ 'plan.form.name' | t }}</label>
          <input
            id="pname"
            type="text"
            formControlName="name"
            maxlength="100"
            [placeholder]="'plan.form.namePlaceholder' | t"
          />
          <app-field-error [control]="form.controls.name" [submitted]="submitted()" />
        </div>
        <div class="field">
          <label for="puni"
            >{{ 'plan.form.university' | t }}
            <span class="hint">({{ 'common.optional' | t }})</span></label
          >
          <input id="puni" type="text" formControlName="university" maxlength="150" />
        </div>
        <div class="field">
          <label for="pterm"
            >{{ 'plan.form.term' | t }}
            <span class="hint">({{ 'common.optional' | t }})</span></label
          >
          <input id="pterm" type="text" formControlName="term" maxlength="60" />
        </div>
      </div>
      <fieldset>
        <legend>{{ 'plan.form.week' | t }}</legend>
        <p class="hint">{{ 'plan.form.weekHint' | t }}</p>
        <div class="days">
          @for (d of allDays; track d) {
            <label
              ><input type="checkbox" [checked]="hasDay(d)" (change)="toggleDay(d)" /><span>{{
                'day.' + d | t
              }}</span></label
            >
          }
        </div>
        <app-field-error [control]="form.controls.workingDays" [submitted]="submitted()" />
      </fieldset>
      @if (error()) {
        <p class="alert bad" role="alert">{{ error() }}</p>
      }
      <div class="row">
        <button type="submit" class="btn primary" [disabled]="busy()">
          {{ 'common.save' | t }}
        </button>
        <button type="button" class="btn ghost" (click)="cancelled.emit()">
          {{ 'common.cancel' | t }}
        </button>
      </div>
    </form>
  `,
})
export class PlanFormComponent {
  readonly plan = input<Plan | null>(null);
  readonly busy = input(false);
  readonly error = input<string | null>(null);
  readonly saved = output<PlanRequest>();
  readonly cancelled = output<void>();
  readonly submitted = signal(false);
  readonly allDays = ALL_DAYS;

  readonly form = inject(FormBuilder).nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    university: [''],
    term: [''],
    workingDays: [['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY'] as Day[], nonEmptyArray],
  });

  constructor() {
    effect(() => {
      const p = this.plan();
      if (p) {
        this.form.setValue({
          name: p.name,
          university: p.university ?? '',
          term: p.term ?? '',
          workingDays: p.workingDays,
        });
      }
    });
  }

  hasDay(d: Day): boolean {
    return this.form.controls.workingDays.value.includes(d);
  }

  toggleDay(d: Day): void {
    const c = this.form.controls.workingDays;
    c.setValue(this.hasDay(d) ? c.value.filter((x) => x !== d) : [...c.value, d]);
    c.markAsTouched();
  }

  showServerErrors(e: ApiError): boolean {
    return applyServerErrors(this.form, e);
  }

  submit(): void {
    this.submitted.set(true);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.saved.emit({
      name: v.name.trim(),
      university: v.university || null,
      term: v.term || null,
      workingDays: v.workingDays,
    });
  }
}
