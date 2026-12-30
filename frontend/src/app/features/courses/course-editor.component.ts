import { Component, effect, inject, input, signal } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { CourseApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError } from '../../core/models';
import { UiService } from '../../core/ui/ui.service';
import { StateComponent, errorText } from '../../shared/state/state.component';
import { applyServerErrors } from '../../shared/validators';
import { PlanContext } from '../plan/plan-context';
import { CourseFieldsComponent } from './course-fields.component';
import { CourseForm, courseForm, toCourseRequest } from './course-form';

@Component({
  selector: 'app-course-editor',
  imports: [ReactiveFormsModule, RouterLink, TPipe, StateComponent, CourseFieldsComponent],
  template: `
    <div class="page-head">
      <h2 class="no-top">
        {{ (courseId() ? 'course.form.editTitle' : 'course.form.newTitle') | t }}
      </h2>
      <a routerLink="../" class="btn ghost small">{{ 'common.back' | t }}</a>
    </div>
    <app-state [loading]="loading()" [error]="loadError()" (retry)="load()">
      @if (form(); as f) {
        <!-- [formGroup] on the <form> itself is what makes Angular intercept submit; without it the
             browser performs a real GET submission and reloads the page. -->
        <form class="card" [formGroup]="f" (ngSubmit)="save()" novalidate>
          <app-course-fields [form]="f" [submitted]="submitted()" />
          @if (error()) {
            <p class="alert bad" role="alert">{{ error() }}</p>
          }
          <div class="row actions">
            <button type="submit" class="btn primary" [disabled]="busy()" data-testid="save-course">
              {{ 'common.save' | t }}
            </button>
            <a routerLink="../" class="btn ghost">{{ 'common.cancel' | t }}</a>
          </div>
        </form>
      }
    </app-state>
  `,
  styles: `
    .no-top {
      margin: 0;
    }
    .actions {
      margin-top: 1rem;
    }
  `,
})
export class CourseEditorComponent {
  private readonly ctx = inject(PlanContext);
  private readonly api = inject(CourseApi);
  private readonly router = inject(Router);
  private readonly ui = inject(UiService);
  private readonly i18n = inject(I18nService);

  readonly courseId = input<string | undefined>();
  readonly form = signal<CourseForm | null>(null);
  readonly loading = signal(false);
  readonly loadError = signal<ApiError | null>(null);
  readonly busy = signal(false);
  readonly submitted = signal(false);
  readonly error = signal<string | null>(null);

  constructor() {
    effect(() => {
      this.courseId();
      this.load();
    });
  }

  load(): void {
    const id = Number(this.courseId());
    if (!id) {
      this.form.set(courseForm());
      return;
    }
    this.loading.set(true);
    this.loadError.set(null);
    this.api.get(id).subscribe({
      next: (c) => {
        this.form.set(courseForm(c));
        this.loading.set(false);
      },
      error: (e: ApiError) => {
        this.loadError.set(e);
        this.loading.set(false);
      },
    });
  }

  save(): void {
    const f = this.form();
    if (!f) {
      return;
    }
    this.submitted.set(true);
    if (f.invalid) {
      f.markAllAsTouched();
      this.error.set(this.i18n.t('validation.mismatch'));
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    const id = Number(this.courseId());
    const request = toCourseRequest(f);
    const call = id ? this.api.update(id, request) : this.api.create(this.ctx.planId(), request);
    call.subscribe({
      next: () => {
        this.ui.toast(this.i18n.t('course.form.saved'));
        this.ctx.reload();
        void this.router.navigate(['/plans', this.ctx.planId(), 'courses']);
      },
      error: (e: ApiError) => {
        if (!applyServerErrors(f, e)) {
          this.error.set(errorText(e, this.i18n));
        }
        this.busy.set(false);
      },
    });
  }
}
