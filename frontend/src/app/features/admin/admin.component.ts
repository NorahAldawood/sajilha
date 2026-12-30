import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { TPipe } from '../../core/i18n/t.pipe';
import { I18nService } from '../../core/i18n/i18n.service';
import { ApiError } from '../../core/models';
import { StateComponent } from '../../shared/state/state.component';

export interface AdminStats {
  registeredUsers: number;
  guests: number;
  activeLast7Days: number;
  activeLast30Days: number;
  newUsersLast7Days: number;
  plans: number;
  courses: number;
  sections: number;
  savedSchedules: number;
  registrationSessions: number;
  completedRegistrations: number;
  coursesRegistered: number;
  coursesSkipped: number;
  signupsPerDay: { day: string; count: number }[];
  topUniversities: { name: string; count: number }[];
}

@Component({
  selector: 'app-admin',
  imports: [TPipe, StateComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page-head">
      <h2 class="no-top">{{ 'admin.title' | t }}</h2>
      <button type="button" class="btn small" (click)="load()" [disabled]="loading()">
        {{ 'admin.refresh' | t }}
      </button>
    </div>
    <app-state [loading]="loading()" [error]="error()" (retry)="load()">
      @if (stats(); as s) {
        <dl class="tiles">
          @for (t of tiles(); track t.label) {
            <div class="tile">
              <dt>{{ t.label | t }}</dt>
              <dd>{{ t.value }}</dd>
            </div>
          }
        </dl>

        <section class="card" aria-labelledby="signups">
          <h3 id="signups" class="no-top">{{ 'admin.signups' | t }}</h3>
          <div
            class="bars"
            role="img"
            [attr.aria-label]="'admin.signupsTotal' | t: { n: signupTotal() }"
          >
            @for (d of s.signupsPerDay; track d.day) {
              <div
                class="bar"
                [style.height.%]="max() ? (d.count / max()) * 100 : 0"
                [title]="d.day + ': ' + d.count"
              >
                @if (d.count) {
                  <span>{{ d.count }}</span>
                }
              </div>
            }
          </div>
          <div class="axis muted">
            <span>{{ s.signupsPerDay[0].day }}</span><span>{{ 'admin.today' | t }}</span>
          </div>
        </section>

        <section class="card" aria-labelledby="unis">
          <h3 id="unis" class="no-top">{{ 'admin.universities' | t }}</h3>
          @if (s.topUniversities.length) {
            <table>
              <tbody>
                @for (u of s.topUniversities; track u.name) {
                  <tr>
                    <td dir="auto">{{ u.name }}</td>
                    <td class="num">{{ u.count }}</td>
                  </tr>
                }
              </tbody>
            </table>
          } @else {
            <p class="muted">{{ 'admin.noUniversities' | t }}</p>
          }
        </section>
        <p class="muted small">{{ 'admin.privacy' | t }}</p>
      }
    </app-state>
  `,
  styles: `
    .page-head {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-block-end: 1rem;
    }
    .tiles {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(11rem, 1fr));
      gap: 0.7rem;
      margin: 0 0 1rem;
    }
    .tile {
      border: 1px solid var(--line);
      border-radius: 8px;
      padding: 0.8rem 1rem;
      background: #fff;
    }
    .tile dt {
      font-size: 0.85rem;
      color: var(--ink-2);
    }
    .tile dd {
      margin: 0.2rem 0 0;
      font-size: 1.6rem;
      font-weight: 700;
      font-variant-numeric: tabular-nums;
      color: var(--navy, #14213a);
    }
    .card {
      margin-block-end: 1rem;
    }
    .bars {
      display: flex;
      align-items: flex-end;
      gap: 3px;
      height: 9rem;
      margin-top: 1.8rem;
      direction: ltr;
    }
    .bar {
      flex: 1;
      min-height: 2px;
      background: var(--accent);
      border-radius: 3px 3px 0 0;
      position: relative;
    }
    .bar span {
      position: absolute;
      top: -1.2rem;
      left: 50%;
      transform: translateX(-50%);
      font-size: 0.7rem;
      color: var(--ink-2);
    }
    .axis {
      display: flex;
      justify-content: space-between;
      font-size: 0.78rem;
      margin-top: 0.3rem;
      direction: ltr;
    }
    table {
      width: 100%;
      border-collapse: collapse;
    }
    td {
      padding: 0.45rem 0.2rem;
      border-bottom: 1px solid var(--line);
    }
    .num {
      text-align: end;
      font-variant-numeric: tabular-nums;
      font-weight: 600;
    }
    .small {
      font-size: 0.82rem;
    }
  `,
})
export class AdminComponent {
  private readonly http = inject(HttpClient);
  readonly i18n = inject(I18nService);
  readonly stats = signal<AdminStats | null>(null);
  readonly loading = signal(true);
  readonly error = signal<ApiError | null>(null);

  readonly max = computed(() =>
    Math.max(0, ...(this.stats()?.signupsPerDay.map((d) => d.count) ?? [0])),
  );
  readonly signupTotal = computed(() =>
    (this.stats()?.signupsPerDay ?? []).reduce((n, d) => n + d.count, 0),
  );
  readonly tiles = computed(() => {
    const s = this.stats();
    if (!s) {
      return [];
    }
    return [
      { label: 'admin.registered', value: s.registeredUsers },
      { label: 'admin.guests', value: s.guests },
      { label: 'admin.active7', value: s.activeLast7Days },
      { label: 'admin.active30', value: s.activeLast30Days },
      { label: 'admin.new7', value: s.newUsersLast7Days },
      { label: 'admin.plans', value: s.plans },
      { label: 'admin.courses', value: s.courses },
      { label: 'admin.schedules', value: s.savedSchedules },
      { label: 'admin.sessions', value: s.registrationSessions },
      { label: 'admin.completed', value: s.completedRegistrations },
      { label: 'admin.registeredCourses', value: s.coursesRegistered },
      { label: 'admin.skipped', value: s.coursesSkipped },
    ] as const;
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.http.get<AdminStats>('/api/admin/stats').subscribe({
      next: (s) => {
        this.stats.set(s);
        this.loading.set(false);
      },
      error: (e: ApiError) => {
        this.error.set(e);
        this.loading.set(false);
      },
    });
  }
}
