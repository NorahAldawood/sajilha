import { FormArray, FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { Course, CourseDraft, CourseRequest, Day, SectionStatus } from '../../core/models';
import { fromClock, toClock } from '../../core/time';
import { timeOrderValidator, timeValidator } from '../../shared/validators';

export type MeetingForm = FormGroup<{
  day: FormControl<Day | null>;
  start: FormControl<string>;
  end: FormControl<string>;
  location: FormControl<string>;
}>;

export type SectionForm = FormGroup<{
  id: FormControl<number | null>;
  sectionNumber: FormControl<string>;
  crn: FormControl<string>;
  instructor: FormControl<string>;
  status: FormControl<SectionStatus>;
  meetings: FormArray<MeetingForm>;
}>;

export type CourseForm = FormGroup<{
  code: FormControl<string>;
  name: FormControl<string>;
  creditHours: FormControl<number | null>;
  sections: FormArray<SectionForm>;
}>;

const fb = new FormBuilder().nonNullable;

export function meetingForm(
  day: Day | null = null,
  start = '',
  end = '',
  location = '',
): MeetingForm {
  return fb.group(
    {
      day: new FormControl<Day | null>(day, Validators.required),
      start: fb.control(start, [Validators.required, timeValidator]),
      end: fb.control(end, [Validators.required, timeValidator]),
      location: fb.control(location, Validators.maxLength(60)),
    },
    { validators: timeOrderValidator('start', 'end') },
  ) as MeetingForm;
}

export function sectionForm(
  init?: Partial<{
    id: number | null;
    sectionNumber: string;
    crn: string;
    instructor: string;
    status: SectionStatus;
  }>,
  meetings: MeetingForm[] = [],
): SectionForm {
  return fb.group({
    id: new FormControl<number | null>(init?.id ?? null),
    sectionNumber: fb.control(init?.sectionNumber ?? '', [
      Validators.required,
      Validators.maxLength(20),
    ]),
    crn: fb.control(init?.crn ?? '', [
      Validators.maxLength(20),
      Validators.pattern(/^[A-Za-z0-9-]*$/),
    ]),
    instructor: fb.control(init?.instructor ?? '', Validators.maxLength(100)),
    status: fb.control<SectionStatus>(init?.status ?? 'OPEN'),
    meetings: fb.array<MeetingForm>(meetings),
  }) as SectionForm;
}

export function courseForm(course?: Course | null): CourseForm {
  const form = fb.group({
    code: fb.control(course?.code ?? '', [
      Validators.required,
      Validators.maxLength(20),
      Validators.pattern(/^[\p{L}\p{N} _.-]+$/u),
    ]),
    name: fb.control(course?.name ?? '', [Validators.required, Validators.maxLength(150)]),
    creditHours: new FormControl<number | null>(course ? course.creditHours : 3, [
      Validators.required,
      Validators.min(0),
      Validators.max(12),
    ]),
    sections: fb.array<SectionForm>([]),
  }) as CourseForm;
  for (const s of course?.sections ?? []) {
    form.controls.sections.push(
      sectionForm(
        {
          id: s.id ?? null,
          sectionNumber: s.sectionNumber,
          crn: s.crn ?? '',
          instructor: s.instructor ?? '',
          status: s.status,
        },
        s.meetings.map((m) =>
          meetingForm(m.day, toClock(m.startMinute), toClock(m.endMinute), m.location ?? ''),
        ),
      ),
    );
  }
  if (!course) {
    form.controls.sections.push(sectionForm({ sectionNumber: '1' }, [meetingForm()]));
  }
  return form;
}

export function courseFormFromDraft(d: CourseDraft): CourseForm {
  const form = courseForm({
    id: 0,
    planId: 0,
    code: d.code ?? '',
    name: d.name ?? '',
    creditHours: d.creditHours ?? (null as unknown as number),
    included: true,
    sections: [],
  });
  for (const s of d.sections) {
    form.controls.sections.push(
      sectionForm(
        {
          sectionNumber: s.sectionNumber ?? '',
          crn: s.crn ?? '',
          instructor: s.instructor ?? '',
          status: s.status,
        },
        s.meetings.map((m) =>
          meetingForm(m.day, toClock(m.startMinute), toClock(m.endMinute), m.location ?? ''),
        ),
      ),
    );
  }
  return form;
}

export function toCourseRequest(form: CourseForm): CourseRequest {
  const v = form.getRawValue();
  return {
    code: v.code.trim(),
    name: v.name.trim(),
    creditHours: Number(v.creditHours),
    sections: v.sections.map((s) => ({
      id: s.id,
      sectionNumber: s.sectionNumber.trim(),
      crn: s.crn.trim() || null,
      instructor: s.instructor.trim() || null,
      status: s.status,
      meetings: s.meetings.map((m) => ({
        day: m.day as Day,
        startMinute: fromClock(m.start) as number,
        endMinute: fromClock(m.end) as number,
        location: m.location.trim() || null,
      })),
    })),
  };
}
