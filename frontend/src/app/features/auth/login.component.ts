import { Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { AuthLayoutComponent } from './auth-layout.component';
import { ApiError } from '../../core/models';
import { FieldErrorComponent } from '../../shared/field-error/field-error.component';
import { errorText } from '../../shared/state/state.component';

@Component({
  selector: 'app-login',
  imports: [AuthLayoutComponent, ReactiveFormsModule, RouterLink, TPipe, FieldErrorComponent],
  template: `
    <app-auth-layout>
      <h1>{{ 'auth.login.heading' | t }}</h1>
      <p class="lead">{{ 'auth.login.lead' | t }}</p>
      <form class="form" [formGroup]="form" (ngSubmit)="submit()" novalidate>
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
            autocomplete="current-password"
          />
          <app-field-error [control]="form.controls.password" [submitted]="submitted()" />
        </div>
        @if (auth.isGuest()) {
          <label class="check"
            ><input type="checkbox" formControlName="mergeGuestData" />
            {{ 'auth.login.merge' | t }}</label
          >
        }
        @if (error()) {
          <p class="alert bad" role="alert">{{ error() }}</p>
        }
        <button type="submit" class="btn primary big wide" [disabled]="busy()">
          {{ 'auth.login.submit' | t }}
        </button>
        <p class="switch">
          {{ 'auth.login.noAccount' | t }}
          <a routerLink="/register">{{ 'auth.register.title' | t }}</a>
        </p>
      </form>
    </app-auth-layout>
  `,
})
export class LoginComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly i18n = inject(I18nService);
  readonly returnUrl = input<string | undefined>();
  readonly busy = signal(false);
  readonly submitted = signal(false);
  readonly error = signal<string | null>(null);

  readonly form = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
    mergeGuestData: [true],
  });

  submit(): void {
    this.submitted.set(true);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { email, password, mergeGuestData } = this.form.getRawValue();
    this.busy.set(true);
    this.error.set(null);
    this.auth.login(email, password, this.auth.isGuest() && mergeGuestData).subscribe({
      next: () => void this.router.navigateByUrl(this.returnUrl() || '/plans'),
      error: (e: ApiError) => {
        this.error.set(errorText(e, this.i18n));
        this.busy.set(false);
      },
    });
  }
}
