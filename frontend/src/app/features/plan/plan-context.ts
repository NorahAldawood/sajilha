import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { PlanApi } from '../../core/api/api';
import { ApiError, Day, Plan } from '../../core/models';

@Injectable()
export class PlanContext {
  private readonly api = inject(PlanApi);
  readonly plan = signal<Plan | null>(null);
  readonly error = signal<ApiError | null>(null);
  readonly planId = computed(() => this.plan()?.id ?? 0);
  readonly workingDays = computed<Day[]>(() => this.plan()?.workingDays ?? []);

  load(id: number): Observable<Plan> {
    this.error.set(null);
    return this.api
      .get(id)
      .pipe(tap({ next: (p) => this.plan.set(p), error: (e: ApiError) => this.error.set(e) }));
  }

  reload(): void {
    const id = this.planId();
    if (id) {
      this.load(id).subscribe({ error: () => undefined });
    }
  }
}
