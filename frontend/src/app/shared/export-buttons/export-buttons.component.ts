import { ChangeDetectionStrategy, Component, inject, input, signal } from '@angular/core';
import { ScheduleApi } from '../../core/api/api';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { ApiError } from '../../core/models';
import { saveDownload } from '../../core/ui/download';
import { UiService } from '../../core/ui/ui.service';
import { errorText } from '../state/state.component';

@Component({
  selector: 'app-export-buttons',
  imports: [TPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="export" role="group" [attr.aria-label]="'schedule.export' | t">
      <span class="label">{{ 'schedule.export' | t }}:</span>
      <button type="button" class="btn small" [disabled]="busy()" (click)="download('xlsx')">
        {{ 'schedule.excel' | t }}
      </button>
    </div>
  `,
  styles: `
    .export {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.4rem;
    }
    .label {
      color: var(--muted);
      font-size: 0.9rem;
    }
  `,
})
export class ExportButtonsComponent {
  private readonly api = inject(ScheduleApi);
  private readonly ui = inject(UiService);
  private readonly i18n = inject(I18nService);
  readonly scheduleId = input.required<number>();
  readonly busy = signal(false);

  download(format: 'xlsx'): void {
    this.busy.set(true);
    this.api.export(this.scheduleId(), format).subscribe({
      next: (res) => {
        saveDownload(res, `sajjilha-schedule.${format}`);
        this.busy.set(false);
      },
      error: (e: ApiError) => {
        this.ui.toast(errorText(e, this.i18n), 'error');
        this.busy.set(false);
      },
    });
  }
}
