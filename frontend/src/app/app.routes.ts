import { Routes } from '@angular/router';
import { adminGuard, registeredGuard, sessionGuard } from './core/auth/session.guard';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./features/landing/landing.component').then((m) => m.LandingComponent),
  },
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'register',
    loadComponent: () =>
      import('./features/auth/register.component').then((m) => m.RegisterComponent),
  },
  {
    path: 'account',
    canActivate: [registeredGuard],
    loadComponent: () =>
      import('./features/auth/account.component').then((m) => m.AccountComponent),
  },
  {
    path: 'admin',
    canActivate: [adminGuard],
    loadComponent: () => import('./features/admin/admin.component').then((m) => m.AdminComponent),
  },
  {
    path: 'plans',
    canActivate: [sessionGuard],
    loadComponent: () => import('./features/plans/plans.component').then((m) => m.PlansComponent),
  },
  {
    path: 'plans/:planId',
    canActivate: [sessionGuard],
    loadComponent: () =>
      import('./features/plan/plan-shell.component').then((m) => m.PlanShellComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'overview' },
      {
        path: 'overview',
        loadComponent: () =>
          import('./features/plan/dashboard.component').then((m) => m.DashboardComponent),
      },
      {
        path: 'courses',
        loadComponent: () =>
          import('./features/courses/courses.component').then((m) => m.CoursesComponent),
      },
      {
        path: 'courses/new',
        loadComponent: () =>
          import('./features/courses/course-editor.component').then((m) => m.CourseEditorComponent),
      },
      {
        path: 'courses/import',
        loadComponent: () =>
          import('./features/courses/ocr-import.component').then((m) => m.OcrImportComponent),
      },
      {
        path: 'courses/:courseId',
        loadComponent: () =>
          import('./features/courses/course-editor.component').then((m) => m.CourseEditorComponent),
      },
      {
        path: 'preferences',
        loadComponent: () =>
          import('./features/preferences/preferences.component').then(
            (m) => m.PreferencesComponent,
          ),
      },
      {
        path: 'settings',
        loadComponent: () =>
          import('./features/plan/plan-settings.component').then((m) => m.PlanSettingsComponent),
      },
      {
        path: 'builder',
        loadComponent: () =>
          import('./features/schedules/builder.component').then((m) => m.BuilderComponent),
      },
      {
        path: 'generate',
        loadComponent: () =>
          import('./features/schedules/generate.component').then((m) => m.GenerateComponent),
      },
      {
        path: 'saved',
        loadComponent: () =>
          import('./features/schedules/saved.component').then((m) => m.SavedComponent),
      },
      {
        path: 'saved/:scheduleId',
        loadComponent: () =>
          import('./features/schedules/schedule-detail.component').then(
            (m) => m.ScheduleDetailComponent,
          ),
      },
      {
        path: 'register',
        loadComponent: () =>
          import('./features/registration/assistant.component').then((m) => m.AssistantComponent),
      },
      {
        path: 'register/:sessionId/summary',
        loadComponent: () =>
          import('./features/registration/summary.component').then((m) => m.SummaryComponent),
      },
    ],
  },
  {
    path: '**',
    loadComponent: () =>
      import('./features/legal/not-found.component').then((m) => m.NotFoundComponent),
  },
];
