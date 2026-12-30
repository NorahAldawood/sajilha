import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { I18nService } from '../../core/i18n/i18n.service';
import { TPipe } from '../../core/i18n/t.pipe';
import { TranslationKey } from '../../core/i18n/en';
import { CourseDraft } from '../../core/models';
import { toClock } from '../../core/time';

export interface PickRow {
  key: string;
  course: number;
  section: number;
  code: string;
  name: string;
  sectionNumber: string;
  crn: string;
  times: string;
  source: string;
  haystack: string;
}

export function normalize(s: string): string {
  return s
    .normalize('NFKC')
    .toLowerCase()
    .replace(/[ً-ْـ]/g, '')
    .replace(/[أإآ]/g, 'ا')
    .replace(/ة/g, 'ه')
    .replace(/ى/g, 'ي')
    .replace(/\s+/g, ' ')
    .trim();
}

export function matches(row: PickRow, query: string): boolean {
  const words = normalize(query).split(' ').filter(Boolean);
  return words.every((w) => row.haystack.includes(w));
}

export function keepPicked(drafts: CourseDraft[], picked: ReadonlySet<string>): CourseDraft[] {
  return drafts
    .map((d, ci) => ({ ...d, sections: d.sections.filter((_, si) => picked.has(`${ci}-${si}`)) }))
    .filter((d) => d.sections.length > 0);
}

@Component({
  selector: 'app-section-picker',
  imports: [FormsModule, TPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="card picker" aria-labelledby="pick-title">
      <h3 id="pick-title" class="no-top">{{ 'pick.title' | t: { n: rows().length } }}</h3>
      <div class="field">
        <label for="pick-search">{{ 'pick.search' | t }}</label>
        <input
          id="pick-search"
          type="text"
          dir="auto"
          autocomplete="off"
          [ngModel]="query()"
          (ngModelChange)="query.set($event)"
          [placeholder]="'pick.searchExample' | t"
          data-testid="pick-search"
        />
      </div>
      <div class="row bar">
        <button
          type="button"
          class="btn small"
          (click)="tickVisible()"
          [disabled]="!visible().length"
          data-testid="pick-visible"
        >
          {{ 'pick.tickVisible' | t: { n: visible().length } }}
        </button>
        <button type="button" class="btn small ghost" (click)="clear()" [disabled]="!picked().size">
          {{ 'pick.clear' | t }}
        </button>
        <span class="muted count" aria-live="polite" data-testid="pick-count">{{
          'pick.count' | t: { n: picked().size }
        }}</span>
      </div>
      <div class="list" role="group" [attr.aria-label]="'pick.title' | t: { n: rows().length }">
        @for (r of visible(); track r.key) {
          <label class="item" [class.on]="picked().has(r.key)">
            <input type="checkbox" [checked]="picked().has(r.key)" (change)="toggle(r.key)" />
            <span class="main">
              <bdi class="code">{{ r.code }}</bdi>
              <span class="name">{{ r.name }}</span>
            </span>
            <span class="sec">{{ 'pick.section' | t: { n: r.sectionNumber } }}</span>
            <bdi class="crn">{{ r.crn }}</bdi>
            <span class="times">{{ r.times }}</span>
            @if (r.source) {
              <span class="source muted">{{ r.source }}</span>
            }
          </label>
        } @empty {
          <p class="muted empty">{{ 'pick.none' | t }}</p>
        }
      </div>
      <div class="row">
        <button
          type="button"
          class="btn primary"
          (click)="done()"
          [disabled]="!picked().size"
          data-testid="pick-done"
        >
          {{ 'pick.continue' | t: { n: picked().size } }}
        </button>
      </div>
    </section>
  `,
  styles: `
    .picker {
      display: grid;
      gap: 0.8rem;
    }
    .bar {
      gap: 0.5rem;
      align-items: center;
      flex-wrap: wrap;
    }
    .count {
      margin-inline-start: auto;
    }
    .list {
      max-height: 28rem;
      overflow: auto;
      border: 1px solid var(--line);
      border-radius: 8px;
    }
    .item {
      display: grid;
      grid-template-columns: auto minmax(10rem, 2fr) auto auto minmax(8rem, 1.4fr);
      gap: 0.3rem 0.9rem;
      align-items: center;
      padding: 0.55rem 0.8rem;
      border-bottom: 1px solid var(--line);
      cursor: pointer;
      font-size: 0.92rem;
    }
    .item:last-child {
      border-bottom: 0;
    }
    .item.on {
      background: var(--surface-2);
    }
    .main {
      display: flex;
      gap: 0.5rem;
      min-width: 0;
    }
    .code {
      font-weight: 700;
      white-space: nowrap;
    }
    .name {
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .crn {
      font-variant-numeric: tabular-nums;
      color: var(--ink-2);
    }
    .times {
      color: var(--ink-2);
      font-size: 0.85rem;
    }
    .source {
      grid-column: 2 / -1;
      font-size: 0.78rem;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .empty {
      padding: 1rem;
      margin: 0;
    }
    @media (max-width: 640px) {
      .item {
        grid-template-columns: auto 1fr auto;
      }
      .times,
      .source {
        grid-column: 2 / -1;
      }
    }
  `,
})
export class SectionPickerComponent {
  private readonly i18n = inject(I18nService);

  readonly drafts = input.required<CourseDraft[]>();
  readonly picks = output<CourseDraft[]>();

  readonly query = signal('');
  readonly picked = signal<Set<string>>(new Set());

  readonly rows = computed<PickRow[]>(() => {
    const out: PickRow[] = [];
    this.drafts().forEach((d, ci) =>
      d.sections.forEach((s, si) => {
        const times = s.meetings
          .map(
            (m) =>
              `${this.i18n.t(`dayShort.${m.day}` as TranslationKey)} ` +
              `\u2066${toClock(m.startMinute)}–${toClock(m.endMinute)}\u2069`,
          )
          .join('، ');
        const row: Omit<PickRow, 'haystack'> = {
          key: `${ci}-${si}`,
          course: ci,
          section: si,
          code: d.code ?? '—',
          name: d.name ?? '',
          sectionNumber: s.sectionNumber ?? '—',
          crn: s.crn ?? '',
          times,
          source: s.sourceText ?? '',
        };
        out.push({
          ...row,
          haystack: normalize(
            [row.code, row.name, row.sectionNumber, row.crn, s.instructor ?? '', row.source].join(
              ' ',
            ),
          ),
        });
      }),
    );
    return out;
  });

  readonly visible = computed(() => {
    const query = this.query();
    return query.trim() ? this.rows().filter((row) => matches(row, query)) : this.rows();
  });

  clear(): void {
    this.picked.set(new Set());
  }

  toggle(key: string): void {
    const next = new Set(this.picked());
    if (next.has(key)) {
      next.delete(key);
    } else {
      next.add(key);
    }
    this.picked.set(next);
  }

  tickVisible(): void {
    const next = new Set(this.picked());
    for (const r of this.visible()) {
      next.add(r.key);
    }
    this.picked.set(next);
  }

  done(): void {
    this.picks.emit(keepPicked(this.drafts(), this.picked()));
  }
}
