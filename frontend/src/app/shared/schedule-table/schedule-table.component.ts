import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { Meeting, ScheduleSection } from '../../core/models';
import { toClock } from '../../core/time';

@Component({
  selector: 'app-schedule-table',
  imports: [TPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th scope="col">{{ 'table.course' | t }}</th>
            <th scope="col">{{ 'table.name' | t }}</th>
            <th scope="col">{{ 'table.section' | t }}</th>
            <th scope="col">{{ 'table.crn' | t }}</th>
            <th scope="col">{{ 'table.instructor' | t }}</th>
            <th scope="col">{{ 'table.credits' | t }}</th>
            <th scope="col">{{ 'table.times' | t }}</th>
          </tr>
        </thead>
        <tbody>
          @for (s of sections(); track s.sectionId) {
            <tr>
              <td>
                <strong>{{ s.courseCode }}</strong>
              </td>
              <td>{{ s.courseName }}</td>
              <td>{{ s.sectionNumber }}</td>
              <td>
                <bdi dir="ltr" class="mono">{{ s.crn || '—' }}</bdi>
              </td>
              <td>{{ s.instructor || '—' }}</td>
              <td>{{ s.creditHours }}</td>
              <td>
                @for (m of s.meetings; track $index) {
                  <div>
                    {{ 'day.' + m.day | t }} <bdi dir="ltr">{{ range(m) }}</bdi>
                  </div>
                } @empty {
                  —
                }
              </td>
            </tr>
          }
        </tbody>
      </table>
    </div>
  `,
})
export class ScheduleTableComponent {
  readonly i18n = inject(I18nService);
  readonly sections = input.required<ScheduleSection[]>();

  range(m: Meeting): string {
    return `${toClock(m.startMinute)}–${toClock(m.endMinute)}`;
  }
}
