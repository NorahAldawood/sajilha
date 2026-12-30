import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TPipe } from '../../core/i18n/t.pipe';
import { Score } from '../../core/models';

@Component({
  selector: 'app-score',
  imports: [TPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ul class="factors">
      @for (c of score().components; track c.factor) {
        <li>
          <div class="row">
            <span class="name">{{ 'factor.' + c.factor | t }}</span>
            <span class="pts">{{ c.points }} / {{ c.maxPoints }}</span>
          </div>
          <div
            class="bar"
            role="meter"
            [attr.aria-valuenow]="c.points"
            aria-valuemin="0"
            [attr.aria-valuemax]="c.maxPoints"
            [attr.aria-label]="'factor.' + c.factor | t"
          >
            <span [style.width.%]="(c.points / c.maxPoints) * 100"></span>
          </div>
          <p class="why">{{ c.explanation }}</p>
        </li>
      }
    </ul>
  `,
  styles: `
    .factors {
      list-style: none;
      padding: 0;
      margin: 0;
      display: grid;
      gap: 0.7rem;
    }
    .row {
      display: flex;
      justify-content: space-between;
      font-size: 0.85rem;
      font-weight: 600;
    }
    .pts {
      color: var(--muted);
      font-variant-numeric: tabular-nums;
    }
    .bar {
      height: 0.45rem;
      background: var(--surface-2);
      border-radius: 99px;
      overflow: hidden;
      margin-block: 0.25rem;
    }
    .bar span {
      display: block;
      height: 100%;
      background: var(--accent);
      border-radius: 99px;
    }
    .why {
      margin: 0;
      font-size: 0.82rem;
      color: var(--ink-2);
    }
  `,
})
export class ScoreComponent {
  readonly score = input.required<Score>();
}
