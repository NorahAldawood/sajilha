import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { TPipe } from '../../core/i18n/t.pipe';
import { Course } from '../../core/models';

@Component({
  selector: 'app-course-picker',
  imports: [TPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <fieldset class="picker" [disabled]="disabled()">
      <legend>{{ 'picker.title' | t }}</legend>
      <div class="chips">
        @for (c of courses(); track c.id) {
          <label class="chip" [class.on]="c.included" data-testid="pick-course">
            <input
              type="checkbox"
              [checked]="c.included"
              (change)="toggled.emit({ course: c, included: !c.included })"
              [attr.aria-label]="c.code + ' · ' + c.name"
            />
            <span class="box" aria-hidden="true">{{ c.included ? '✓' : '' }}</span>
            <bdi dir="auto" class="code">{{ c.code }}</bdi>
            <span class="muted small">{{ c.creditHours }} {{ 'common.credits' | t }}</span>
          </label>
        }
      </div>
      <p class="small" data-testid="pick-summary">
        {{
          'picker.summary'
            | t: { n: includedCount(), total: courses().length, credits: includedCredits() }
        }}
      </p>
    </fieldset>
  `,
  styles: `
    .picker {
      border: 1px solid var(--line);
      border-radius: var(--radius);
      padding: 0.8rem 1rem;
      margin: 0 0 1rem;
      background: var(--surface);
      display: grid;
      gap: 0.5rem;
    }
    legend {
      font-weight: 700;
      padding-inline: 0.3rem;
    }
    .hint,
    .small {
      margin: 0;
    }
    .small {
      font-size: 0.85rem;
    }
    .chips {
      display: flex;
      flex-wrap: wrap;
      gap: 0.5rem;
    }
    .chip {
      position: relative;
      display: inline-flex;
      align-items: center;
      gap: 0.45rem;
      padding: 0.4rem 0.75rem;
      border-radius: 999px;
      border: 1.5px solid var(--line);
      cursor: pointer;
      background: var(--surface-2);
      color: var(--muted);
      user-select: none;
    }
    .chip input {
      position: absolute;
      opacity: 0;
      width: 1px;
      height: 1px;
    }
    .chip:focus-within {
      outline: 3px solid var(--accent-soft);
      outline-offset: 2px;
    }
    .box {
      width: 1.15rem;
      height: 1.15rem;
      border-radius: 5px;
      border: 1.5px solid currentColor;
      display: inline-grid;
      place-items: center;
      font-size: 0.8rem;
      font-weight: 800;
      line-height: 1;
    }
    .chip.on {
      border-color: var(--accent);
      background: var(--accent-bg);
      color: var(--ink);
    }
    .chip.on .box {
      background: var(--accent);
      border-color: var(--accent);
      color: #fff;
    }
    .code {
      font-weight: 700;
    }
    fieldset:disabled .chip {
      cursor: progress;
      opacity: 0.7;
    }
  `,
})
export class CoursePickerComponent {
  readonly courses = input.required<Course[]>();
  readonly disabled = input(false);
  readonly toggled = output<{ course: Course; included: boolean }>();

  readonly includedCount = computed(() => this.courses().filter((c) => c.included).length);
  readonly includedCredits = computed(() =>
    this.courses()
      .filter((c) => c.included)
      .reduce((s, c) => s + c.creditHours, 0),
  );
}
