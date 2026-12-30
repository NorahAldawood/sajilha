import { AbstractControl, FormGroup, ValidationErrors, ValidatorFn } from '@angular/forms';
import { ApiError } from '../core/models';
import { fromClock } from '../core/time';

export const PASSWORD_PATTERN = /^(?=.*\p{L})(?=.*\d).{8,64}$/u;

export function passwordValidator(control: AbstractControl): ValidationErrors | null {
  const v = control.value as string | null;
  return !v || PASSWORD_PATTERN.test(v) ? null : { password: true };
}

export function timeValidator(control: AbstractControl): ValidationErrors | null {
  const v = control.value as string | null;
  if (!v) {
    return null;
  }
  return fromClock(v) === null ? { time: true } : null;
}

export function timeOrderValidator(startKey: string, endKey: string): ValidatorFn {
  return (group: AbstractControl): ValidationErrors | null => {
    const start = fromClock(group.get(startKey)?.value);
    const endControl = group.get(endKey);
    const end = fromClock(endControl?.value);
    if (start !== null && end !== null && end <= start) {
      endControl?.setErrors({ ...(endControl.errors ?? {}), timeOrder: true });
      return { timeOrder: true };
    }
    if (endControl?.errors?.['timeOrder']) {
      const { timeOrder: _removed, ...rest } = endControl.errors;
      endControl.setErrors(Object.keys(rest).length ? rest : null);
    }
    return null;
  };
}

export function nonEmptyArray(control: AbstractControl): ValidationErrors | null {
  const v = control.value as unknown[] | null;
  return v && v.length ? null : { days: true };
}

export function applyServerErrors(form: FormGroup, error: ApiError): boolean {
  let mapped = false;
  for (const fe of error.fieldErrors ?? []) {
    const control = form.get(fe.field.replace(/\[(\d+)\]/g, '.$1'));
    if (control) {
      control.setErrors({ ...(control.errors ?? {}), server: fe.message });
      control.markAsTouched();
      mapped = true;
    }
  }
  return mapped;
}
