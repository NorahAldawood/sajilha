import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { AuthLayoutComponent } from './auth-layout.component';
import { ApiError } from '../../core/models';
import { FieldErrorComponent } from '../../shared/field-error/field-error.component';
import { errorText } from '../../shared/state/state.component';
import { applyServerErrors, passwordValidator } from '../../shared/validators';

@Component({
  selector: 'app-register',
  imports: [AuthLayoutComponent, ReactiveFormsModule, RouterLink, TPipe, FieldErrorComponent],
  template: `
    <app-auth-layout>
      <h1>{{ 'auth.register.heading' | t }}</h1>
      <p class="lead">{{ 'auth.register.lead' | t }}</p>
      @if (auth.isGuest()) {
        <p class="alert info">{{ 'auth.register.guestNote' | t }}</p>
      }
      <form class="form" [formGroup]="form" (ngSubmit)="submit()" novalidate>
        <div class="field">
          <label for="name"
            >{{ 'auth.displayName' | t }}
            <span class="hint">({{ 'common.optional' | t }})</span></label
          >
          <input
            id="name"
            type="text"
            formControlName="displayName"
            autocomplete="name"
            maxlength="100"
          />
        </div>
        <div class="field">
          <label for="email">{{ 'auth.email' | t }}</label>
          <input id="email" type="email" formControlName="email" autocomplete="email" />
          <app-field-error [control]="form.controls.email" [submitted]="submitted()" />
        </div>
        <div class="field">
          <label for="password">{{ 'auth.password' | t }}</label>
          <input
            id="password"
            type="password"
            formControlName="password"
            autocomplete="new-password"
            aria-describedby="pw-hint"
          />
          <span id="pw-hint" class="hint">{{ 'auth.passwordHint' | t }}</span>
          <app-field-error [control]="form.controls.password" [submitted]="submitted()" />
        </div>
        @if (error()) {
          <p class="alert bad" role="alert">{{ error() }}</p>
        }
        <button type="submit" class="btn primary big wide" [disabled]="busy()">
          {{ 'auth.register.submit' | t }}
        </button>
        <p class="muted">
          {{ 'landing.haveAccount' | t }} <a routerLink="/login">{{ 'nav.signIn' | t }}</a>
        </p>
      </form>
    </app-auth-layout>
  `,
})
export class RegisterComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly i18n = inject(I18nService);
  readonly busy = signal(false);
  readonly submitted = signal(false);
  readonly error = signal<string | null>(null);

  readonly form = inject(FormBuilder).nonNullable.group({
    displayName: [''],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', [Validators.required, passwordValidator]],
  });

  submit(): void {
    this.submitted.set(true);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { email, password, displayName } = this.form.getRawValue();
    this.busy.set(true);
    this.error.set(null);
    this.auth.register(email, password, displayName || null).subscribe({
      next: () => void this.router.navigate(['/plans']),
      error: (e: ApiError) => {
        if (!applyServerErrors(this.form, e)) {
          this.error.set(errorText(e, this.i18n));
        }
        this.busy.set(false);
      },
    });
  }
}
