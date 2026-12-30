import { Component, inject, input, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { PlanApi } from '../../core/api/api';
import { AuthService } from '../../core/auth/auth.service';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError } from '../../core/models';
import { errorText } from '../../shared/state/state.component';

@Component({
  selector: 'app-landing',
  imports: [TPipe],
  templateUrl: './landing.component.html',
  styleUrl: './landing.component.css',
})
export class LandingComponent {
  private readonly auth = inject(AuthService);
  private readonly plans = inject(PlanApi);
  private readonly router = inject(Router);
  private readonly i18n = inject(I18nService);

  readonly returnUrl = input<string | undefined>();
  readonly busy = signal<'demo' | 'start' | null>(null);
  readonly error = signal<string | null>(null);

  async tryDemo(): Promise<void> {
    await this.run('demo', async () => {
      await this.ensureSession();
      const planId = await firstValueFrom(this.plans.createSample());
      await this.router.navigate(['/plans', planId, 'generate']);
    });
  }

  async start(): Promise<void> {
    await this.run('start', async () => {
      await this.ensureSession();
      await this.router.navigateByUrl(this.returnUrl() || '/plans');
    });
  }

  private async ensureSession(): Promise<void> {
    if (!this.auth.me()) {
      await firstValueFrom(this.auth.startGuest());
    }
  }

  private async run(kind: 'demo' | 'start', task: () => Promise<void>): Promise<void> {
    this.busy.set(kind);
    this.error.set(null);
    try {
      await task();
    } catch (e) {
      this.error.set(errorText(e as ApiError, this.i18n));
    } finally {
      this.busy.set(null);
    }
  }
}
