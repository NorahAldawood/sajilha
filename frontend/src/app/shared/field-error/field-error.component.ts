import { Component, input } from '@angular/core';
import { AbstractControl } from '@angular/forms';
import { TPipe } from '../../core/i18n/t.pipe';
import { TranslationKey } from '../../core/i18n/en';

@Component({
  selector: 'app-field-error',
  imports: [TPipe],
  template: `
    @if (visible) {
      <span class="field-error" role="alert">
        @if (server) {
          {{ server }}
        } @else {
          {{ key | t }}
        }
      </span>
    }
  `,
})
export class FieldErrorComponent {
  readonly control = input.required<AbstractControl | null>();
  readonly submitted = input(false);

  get visible(): boolean {
    const c = this.control();
    return !!c && c.invalid && (c.touched || c.dirty || this.submitted());
  }

  get server(): string | null {
    const e = this.control()?.errors;
    return e?.['server'] ? String(e['server']) : null;
  }

  get key(): TranslationKey {
    return errorKey(this.control()?.errors ?? null);
  }
}

export function errorKey(e: Record<string, unknown> | null): TranslationKey {
  if (!e) return 'validation.mismatch';
  if (e['required']) return 'validation.required';
  if (e['email']) return 'validation.email';
  if (e['password']) return 'validation.password';
  if (e['timeOrder']) return 'validation.timeOrder';
  if (e['time']) return 'validation.time';
  if (e['min']) return 'validation.min';
  if (e['max']) return 'validation.max';
  if (e['maxlength']) return 'validation.maxlength';
  if (e['pattern']) return 'validation.pattern';
  if (e['days']) return 'validation.days';
  return 'validation.mismatch';
}
