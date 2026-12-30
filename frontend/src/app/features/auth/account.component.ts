import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError } from '../../core/models';
import { UiService } from '../../core/ui/ui.service';
import { errorText } from '../../shared/state/state.component';

@Component({
  selector: 'app-account',
  imports: [ReactiveFormsModule, TPipe],
  template: `
    <h1>{{ 'account.title' | t }}</h1>
    <p class="muted">{{ auth.me()?.email }}</p>
    <div>
      <form class="form card danger-zone" [formGroup]="del" (ngSubmit)="deleteAccount()" novalidate>
        <h2>{{ 'account.delete.title' | t }}</h2>
        <p>{{ 'account.delete.warning' | t }}</p>
        <div class="field">
          <label for="delpw">{{ 'account.delete.confirm' | t }}</label>
          <input
            id="delpw"
            type="password"
            formControlName="password"
            autocomplete="current-password"
          />
        </div>
        @if (deleteError()) {
          <p class="alert bad" role="alert">{{ deleteError() }}</p>
        }
        <button type="submit" class="btn danger" [disabled]="del.invalid">
          {{ 'account.delete.submit' | t }}
        </button>
      </form>
    </div>
  `,
  styles: `
    .danger-zone {
      border-color: #fecaca;
    }
    .danger-zone h2 {
      color: var(--danger);
      margin-top: 0;
    }
    h2 {
      margin-top: 0;
    }
  `,
})
export class AccountComponent {
  readonly auth = inject(AuthService);
  private readonly ui = inject(UiService);
  private readonly i18n = inject(I18nService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder).nonNullable;
  readonly deleteError = signal<string | null>(null);

  readonly del = this.fb.group({ password: ['', Validators.required] });

  async deleteAccount(): Promise<void> {
    const ok = await this.ui.confirm(
      this.i18n.t('account.delete.title'),
      this.i18n.t('account.delete.warning'),
      this.i18n.t('account.delete.submit'),
      true,
    );
    if (!ok) {
      return;
    }
    this.auth.deleteAccount(this.del.getRawValue().password).subscribe({
      next: () => void this.router.navigate(['/']),
      error: (e: ApiError) => this.deleteError.set(errorText(e, this.i18n)),
    });
  }
}
