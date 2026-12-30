import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CourseApi, OcrApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { TranslationKey } from '../../core/i18n/en';
import { ApiError, CourseDraft, OcrResult } from '../../core/models';
import { UiService } from '../../core/ui/ui.service';
import { StateComponent, errorText } from '../../shared/state/state.component';
import { applyServerErrors } from '../../shared/validators';
import { PlanContext } from '../plan/plan-context';
import { CourseFieldsComponent } from './course-fields.component';
import { SectionPickerComponent } from './section-picker.component';
import { CourseForm, courseFormFromDraft, toCourseRequest } from './course-form';

export const PICK_ABOVE = 10;

interface Review {
  draft: CourseDraft;
  form: CourseForm;
  submitted: boolean;
  saved: boolean;
  error: string | null;
}

@Component({
  selector: 'app-ocr-import',
  imports: [RouterLink, TPipe, StateComponent, CourseFieldsComponent, SectionPickerComponent],
  templateUrl: './ocr-import.component.html',
  styles: `
    .upload {
      display: grid;
      gap: 0.8rem;
    }
    .file {
      display: inline-flex;
    }
    .file input {
      position: absolute;
      opacity: 0;
      width: 1px;
      height: 1px;
    }
    .missing-list {
      margin: 0.3rem 0 0;
      padding-inline-start: 1.2rem;
    }
    .review {
      display: grid;
      gap: 1rem;
    }
    .saved {
      border-color: #bbf7d0;
      background: #f0fdf4;
    }
    details pre {
      white-space: pre-wrap;
      font-size: 0.8rem;
      background: var(--surface-2);
      padding: 0.6rem;
      border-radius: 8px;
    }
  `,
})
export class OcrImportComponent {
  private static readonly SHEETS =
    '.xlsx,.xls,.csv,' +
    'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,application/vnd.ms-excel,text/csv';

  readonly screenshots = signal(false);

  private readonly ctx = inject(PlanContext);
  private readonly ocr = inject(OcrApi);
  private readonly courses = inject(CourseApi);
  private readonly ui = inject(UiService);
  readonly i18n = inject(I18nService);

  readonly reading = signal(false);
  readonly error = signal<ApiError | null>(null);
  readonly result = signal<OcrResult | null>(null);
  readonly reviews = signal<Review[]>([]);
  readonly picking = signal(false);

  constructor() {
    this.ocr
      .options()
      .subscribe({ next: (o) => this.screenshots.set(o.screenshots), error: () => {} });
  }

  get accept(): string {
    return this.screenshots()
      ? OcrImportComponent.SHEETS + ',.png,.jpg,.jpeg,image/png,image/jpeg'
      : OcrImportComponent.SHEETS;
  }

  onFile(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (file) {
      this.run(this.ocr.importFile(file));
    }
    (event.target as HTMLInputElement).value = '';
  }

  private run(call: ReturnType<OcrApi['importFile']>): void {
    this.reading.set(true);
    this.error.set(null);
    this.result.set(null);
    call.subscribe({
      next: (r) => {
        this.result.set(r);
        const sections = r.courses.reduce((n, c) => n + c.sections.length, 0);
        this.picking.set(sections > PICK_ABOVE);
        this.showReviews(this.picking() ? [] : r.courses);
        this.reading.set(false);
      },
      error: (e: ApiError) => {
        this.error.set(e);
        this.reading.set(false);
      },
    });
  }

  picked(drafts: CourseDraft[]): void {
    this.picking.set(false);
    this.showReviews(drafts);
  }

  readonly pickAbove = PICK_ABOVE;

  sectionTotal(r: OcrResult): number {
    return r.courses.reduce((n, c) => n + c.sections.length, 0);
  }

  repick(): void {
    this.reviews.set([]);
    this.picking.set(true);
  }

  private showReviews(drafts: CourseDraft[]): void {
    this.reviews.set(
      drafts.map((draft) => ({
        draft,
        form: courseFormFromDraft(draft),
        submitted: false,
        saved: false,
        error: null,
      })),
    );
  }

  missingLabel(field: string): string {
    return this.i18n.t(`ocr.missing.${field}` as TranslationKey);
  }

  sectionMissing(draft: CourseDraft): string[] {
    const out: string[] = [];
    draft.sections.forEach((s, i) => {
      for (const f of s.missingFields) {
        out.push(
          `${this.i18n.t('course.form.section')} ${s.sectionNumber ?? i + 1}: ${this.missingLabel(f)}`,
        );
      }
    });
    return out;
  }

  save(review: Review): void {
    this.update(review, { submitted: true, error: null });
    if (review.form.invalid) {
      review.form.markAllAsTouched();
      this.update(review, { error: this.i18n.t('validation.mismatch') });
      return;
    }
    this.courses.create(this.ctx.planId(), toCourseRequest(review.form)).subscribe({
      next: (c) => {
        this.update(review, { saved: true });
        this.ui.toast(this.i18n.t('ocr.savedCourse', { code: c.code }));
        this.ctx.reload();
      },
      error: (e: ApiError) => {
        if (!applyServerErrors(review.form, e)) {
          this.update(review, { error: errorText(e, this.i18n) });
        }
      },
    });
  }

  private update(review: Review, patch: Partial<Review>): void {
    Object.assign(review, patch);
    this.reviews.update((list) => [...list]);
  }
}
