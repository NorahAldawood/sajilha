import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { toApiError } from '../../core/http/api-error';
import { ApiError } from '../../core/models';

@Component({
  selector: 'app-state',
  imports: [TPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (loading()) {
      <div class="state" role="status" aria-live="polite">
        <span class="spinner" aria-hidden="true"></span>
        <span>{{ loadingText() || ('common.loading' | t) }}</span>
      </div>
    } @else if (error()) {
      <div class="state error" role="alert">
        <strong>{{ 'error.title' | t }}</strong>
        <p>{{ errorMessage() }}</p>
        <button type="button" class="btn" (click)="retry.emit()">{{ 'common.retry' | t }}</button>
      </div>
    } @else if (empty()) {
      <div class="state empty">
        <strong>{{ 'empty.title' | t }}</strong>
        <p>{{ emptyText() }}</p>
        <ng-content select="[empty-action]" />
      </div>
    } @else {
      <ng-content />
    }
  `,
  styles: `
    .state {
      display: grid;
      justify-items: center;
      gap: 0.6rem;
      text-align: center;
      padding: 2.5rem 1rem;
      border: 1px dashed var(--line);
      border-radius: var(--radius);
      background: var(--surface);
      color: var(--ink-2);
    }
    .state.error {
      border-color: #fecaca;
      background: #fef2f2;
      color: #7f1d1d;
    }
    .state p {
      margin: 0;
      max-width: 42rem;
    }
    .spinner {
      width: 1.6rem;
      height: 1.6rem;
      border: 3px solid var(--line);
      border-top-color: var(--accent);
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    @keyframes spin {
      to {
        transform: rotate(360deg);
      }
    }
    @media (prefers-reduced-motion: reduce) {
      .spinner {
        animation-duration: 3s;
      }
    }
  `,
})
export class StateComponent {
  private readonly i18n = inject(I18nService);
  readonly loading = input(false);
  readonly loadingText = input<string>('');
  readonly error = input<ApiError | null>(null);
  readonly empty = input(false);
  readonly emptyText = input('');
  readonly retry = output<void>();

  readonly errorMessage = computed(() => errorText(this.error(), this.i18n));
}

export function errorText(raw: ApiError | unknown | null, i18n: I18nService): string {
  if (!raw) {
    return '';
  }
  const error = toApiError(raw);
  if (error.code === 'NETWORK') {
    return i18n.t('error.network');
  }
  if (error.code === 'SERVER_STARTING') {
    return i18n.t('error.serverStarting');
  }
  return error.message || i18n.t('error.title');
}
