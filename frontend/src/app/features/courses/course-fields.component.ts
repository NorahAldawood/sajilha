import { Component, input } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { TPipe } from '../../core/i18n/t.pipe';
import { ALL_DAYS, SectionDraft } from '../../core/models';
import { FieldErrorComponent } from '../../shared/field-error/field-error.component';
import { TimeSelectComponent } from '../../shared/time-select/time-select.component';
import { CourseForm, SectionForm, meetingForm, sectionForm } from './course-form';

@Component({
  selector: 'app-course-fields',
  imports: [ReactiveFormsModule, TPipe, FieldErrorComponent, TimeSelectComponent],
  templateUrl: './course-fields.component.html',
  styleUrl: './course-fields.component.css',
})
export class CourseFieldsComponent {
  readonly form = input.required<CourseForm>();
  readonly submitted = input(false);
  readonly courseConfidence = input<Record<string, number> | null>(null);
  readonly sectionDrafts = input<SectionDraft[] | null>(null);
  readonly days = ALL_DAYS;

  addSection(): void {
    const next = String(this.form().controls.sections.length + 1);
    this.form().controls.sections.push(sectionForm({ sectionNumber: next }, [meetingForm()]));
  }

  removeSection(i: number): void {
    this.form().controls.sections.removeAt(i);
  }

  addMeeting(section: SectionForm): void {
    section.controls.meetings.push(meetingForm());
  }

  removeMeeting(section: SectionForm, i: number): void {
    section.controls.meetings.removeAt(i);
  }

  courseClass(field: string): string {
    return confidenceClass(this.courseConfidence()?.[field]);
  }

  sectionClass(index: number, field: string): string {
    return confidenceClass(this.sectionDrafts()?.[index]?.fieldConfidence?.[field]);
  }
}

export function confidenceClass(value: number | undefined): string {
  if (value === undefined) {
    return '';
  }
  if (value === 0) {
    return 'missing';
  }
  return value < 0.8 ? 'uncertain' : '';
}
