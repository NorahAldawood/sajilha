import { Component, inject, signal, viewChild } from '@angular/core';
import { Router } from '@angular/router';
import { PlanApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError, PlanRequest } from '../../core/models';
import { UiService } from '../../core/ui/ui.service';
import { errorText } from '../../shared/state/state.component';
import { PlanContext } from './plan-context';
import { PlanFormComponent } from './plan-form.component';

@Component({
  selector: 'app-plan-settings',
  imports: [TPipe, PlanFormComponent],
  template: `
    <section class="card">
      <h2 style="margin-top:0">{{ 'plan.form.title' | t }}</h2>
      <app-plan-form
        [plan]="ctx.plan()"
        [busy]="busy()"
        [error]="error()"
        (saved)="save($event)"
        (cancelled)="back()"
      />
    </section>
  `,
})
export class PlanSettingsComponent {
  readonly ctx = inject(PlanContext);
  private readonly api = inject(PlanApi);
  private readonly router = inject(Router);
  private readonly ui = inject(UiService);
  private readonly i18n = inject(I18nService);
  private readonly formRef = viewChild(PlanFormComponent);
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);

  save(body: PlanRequest): void {
    this.busy.set(true);
    this.api.update(this.ctx.planId(), body).subscribe({
      next: (plan) => {
        this.ctx.plan.set(plan);
        this.ui.toast(this.i18n.t('common.save'));
        this.back();
      },
      error: (e: ApiError) => {
        if (!this.formRef()?.showServerErrors(e)) {
          this.error.set(errorText(e, this.i18n));
        }
        this.busy.set(false);
      },
    });
  }

  back(): void {
    void this.router.navigate(['/plans', this.ctx.planId(), 'overview']);
  }
}
