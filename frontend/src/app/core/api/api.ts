import { HttpClient, HttpResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  Alternatives,
  Course,
  CourseRequest,
  GenerateResponse,
  OcrResult,
  Plan,
  PlanDashboard,
  PlanRequest,
  Preferences,
  PreviewResponse,
  RegistrationSession,
  RegistrationSummary,
  SavedSchedule,
  Section,
  SectionStatus,
} from '../models';

@Injectable({ providedIn: 'root' })
export class PlanApi {
  private readonly http = inject(HttpClient);

  list(): Observable<Plan[]> {
    return this.http.get<Plan[]>('/api/plans');
  }

  get(id: number): Observable<Plan> {
    return this.http.get<Plan>(`/api/plans/${id}`);
  }

  create(body: PlanRequest): Observable<Plan> {
    return this.http.post<Plan>('/api/plans', body);
  }

  update(id: number, body: PlanRequest): Observable<Plan> {
    return this.http.put<Plan>(`/api/plans/${id}`, body);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/plans/${id}`);
  }

  savePreferences(id: number, prefs: Preferences): Observable<Preferences> {
    return this.http.put<Preferences>(`/api/plans/${id}/preferences`, prefs);
  }

  dashboard(id: number): Observable<PlanDashboard> {
    return this.http.get<PlanDashboard>(`/api/plans/${id}/dashboard`);
  }

  createSample(): Observable<number> {
    return this.http.post<{ planId: number }>('/api/demo/plan', {}).pipe(map((r) => r.planId));
  }
}

@Injectable({ providedIn: 'root' })
export class CourseApi {
  private readonly http = inject(HttpClient);

  list(planId: number): Observable<Course[]> {
    return this.http.get<Course[]>(`/api/plans/${planId}/courses`);
  }

  get(id: number): Observable<Course> {
    return this.http.get<Course>(`/api/courses/${id}`);
  }

  create(planId: number, body: CourseRequest): Observable<Course> {
    return this.http.post<Course>(`/api/plans/${planId}/courses`, body);
  }

  update(id: number, body: CourseRequest): Observable<Course> {
    return this.http.put<Course>(`/api/courses/${id}`, body);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/courses/${id}`);
  }

  setIncluded(id: number, included: boolean): Observable<Course> {
    return this.http.patch<Course>(`/api/courses/${id}/included`, { included });
  }

  setPicks(
    courseId: number,
    pickedSectionId: number | null,
    backupSectionIds: number[],
  ): Observable<Course> {
    return this.http.put<Course>(`/api/courses/${courseId}/picks`, {
      pickedSectionId,
      backupSectionIds,
    });
  }

  setSectionStatus(sectionId: number, status: SectionStatus): Observable<Section> {
    return this.http.patch<Section>(`/api/sections/${sectionId}/status`, { status });
  }
}

@Injectable({ providedIn: 'root' })
export class ScheduleApi {
  private readonly http = inject(HttpClient);

  generate(planId: number, limit = 50, preferences?: Preferences): Observable<GenerateResponse> {
    return this.http.post<GenerateResponse>(`/api/plans/${planId}/schedules/generate`, {
      limit,
      preferences,
    });
  }

  preview(planId: number, preferences: Preferences): Observable<PreviewResponse> {
    return this.http.post<PreviewResponse>(`/api/plans/${planId}/schedules/preview`, preferences);
  }

  list(planId: number): Observable<SavedSchedule[]> {
    return this.http.get<SavedSchedule[]>(`/api/plans/${planId}/schedules`);
  }

  get(id: number): Observable<SavedSchedule> {
    return this.http.get<SavedSchedule>(`/api/schedules/${id}`);
  }

  save(
    planId: number,
    label: string,
    sectionIds: number[],
    select: boolean,
  ): Observable<SavedSchedule> {
    return this.http.post<SavedSchedule>(`/api/plans/${planId}/schedules`, {
      label,
      sectionIds,
      select,
    });
  }

  select(id: number): Observable<SavedSchedule> {
    return this.http.post<SavedSchedule>(`/api/schedules/${id}/select`, {});
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/schedules/${id}`);
  }

  export(id: number, format: 'xlsx'): Observable<HttpResponse<Blob>> {
    return this.http.get(`/api/schedules/${id}/export/${format}`, {
      observe: 'response',
      responseType: 'blob',
    });
  }
}

@Injectable({ providedIn: 'root' })
export class RegistrationApi {
  private readonly http = inject(HttpClient);

  start(scheduleId: number): Observable<RegistrationSession> {
    return this.http.post<RegistrationSession>(`/api/schedules/${scheduleId}/registration`, {});
  }

  active(planId: number): Observable<RegistrationSession | null> {
    return this.http
      .get<RegistrationSession | null>(`/api/plans/${planId}/registration/active`)
      .pipe(map((s) => s ?? null));
  }

  get(id: number): Observable<RegistrationSession> {
    return this.http.get<RegistrationSession>(`/api/registration/${id}`);
  }

  registered(id: number, itemId: number): Observable<RegistrationSession> {
    return this.http.post<RegistrationSession>(
      `/api/registration/${id}/items/${itemId}/registered`,
      {},
    );
  }

  unavailable(id: number, itemId: number): Observable<Alternatives> {
    return this.http.post<Alternatives>(`/api/registration/${id}/items/${itemId}/unavailable`, {});
  }

  alternatives(id: number, itemId: number): Observable<Alternatives> {
    return this.http.get<Alternatives>(`/api/registration/${id}/items/${itemId}/alternatives`);
  }

  accept(id: number, itemId: number, sectionId: number): Observable<RegistrationSession> {
    return this.http.post<RegistrationSession>(
      `/api/registration/${id}/items/${itemId}/accept-alternative`,
      { sectionId },
    );
  }

  skip(id: number, itemId: number): Observable<RegistrationSession> {
    return this.http.post<RegistrationSession>(`/api/registration/${id}/items/${itemId}/skip`, {});
  }

  retry(id: number, itemId: number): Observable<RegistrationSession> {
    return this.http.post<RegistrationSession>(`/api/registration/${id}/items/${itemId}/retry`, {});
  }

  complete(id: number): Observable<RegistrationSummary> {
    return this.http.post<RegistrationSummary>(`/api/registration/${id}/complete`, {});
  }

  summary(id: number): Observable<RegistrationSummary> {
    return this.http.get<RegistrationSummary>(`/api/registration/${id}/summary`);
  }

  abandon(id: number): Observable<void> {
    return this.http.delete<void>(`/api/registration/${id}`);
  }
}

@Injectable({ providedIn: 'root' })
export class OcrApi {
  private readonly http = inject(HttpClient);

  importFile(file: File): Observable<OcrResult> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<OcrResult>('/api/import/file', form);
  }

  options(): Observable<{ screenshots: boolean }> {
    return this.http.get<{ screenshots: boolean }>('/api/import/options');
  }
}
