import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { Score, Stats } from '../../core/models';
import { duration, toClock } from '../../core/time';

@Component({
  selector: 'app-stats',
  imports: [TPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <dl class="cards">
      @if (score()) {
        <div class="card accent">
          <dt>{{ 'stats.score' | t }}</dt>
          <dd>{{ score()!.total }}<small>/100</small></dd>
        </div>
      }
      <div class="card">
        <dt>{{ 'stats.credits' | t }}</dt>
        <dd>{{ stats().creditHours }}</dd>
      </div>
      <div class="card">
        <dt>{{ 'stats.days' | t }}</dt>
        <dd>{{ stats().daysUsed.length }}</dd>
      </div>
      <div class="card">
        <dt>{{ 'stats.earliest' | t }}</dt>
        <dd>
          <bdi dir="ltr">{{ clock(stats().earliestStart) }}</bdi>
        </dd>
      </div>
      <div class="card">
        <dt>{{ 'stats.latest' | t }}</dt>
        <dd>
          <bdi dir="ltr">{{ clock(stats().latestEnd) }}</bdi>
        </dd>
      </div>
      <div class="card">
        <dt>{{ 'stats.gaps' | t }}</dt>
        <dd>{{ dur(stats().totalGapMinutes) }}</dd>
      </div>
      <div class="card">
        <dt>{{ 'stats.longestGap' | t }}</dt>
        <dd>{{ dur(stats().longestGapMinutes) }}</dd>
      </div>
    </dl>
  `,
  styles: `
    .cards {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(8.5rem, 1fr));
      gap: 0.6rem;
      margin: 0;
    }
    .card {
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: var(--radius);
      padding: 0.7rem 0.8rem;
    }
    .card.accent {
      border-color: var(--accent-soft);
      background: var(--accent-bg);
    }
    dt {
      font-size: 0.78rem;
      color: var(--muted);
    }
    dd {
      margin: 0.2rem 0 0;
      font-size: 1.35rem;
      font-weight: 700;
    }
    small {
      font-size: 0.8rem;
      color: var(--muted);
      font-weight: 500;
    }
  `,
})
export class StatsComponent {
  private readonly i18n = inject(I18nService);
  readonly stats = input.required<Stats>();
  readonly score = input<Score | null>(null);

  clock(m: number | null): string {
    return m === null ? '—' : toClock(m);
  }

  dur(m: number): string {
    return duration(m, this.i18n.t('common.hours'), this.i18n.t('common.minutes'));
  }
}
