import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../auth/auth.service';
import { I18nService } from '../i18n/i18n.service';
import { toApiError } from './api-error';

export const languageInterceptor: HttpInterceptorFn = (req, next) => {
  const lang = inject(I18nService).lang();
  return next(req.clone({ setHeaders: { 'Accept-Language': lang } }));
};

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return next(req).pipe(
    catchError((err) => {
      const apiError = toApiError(err);
      if (apiError.status === 401 && !req.url.startsWith('/api/auth/')) {
        auth.clear();
        void router.navigate(['/'], { queryParams: { returnUrl: router.url } });
      }
      return throwError(() => apiError);
    }),
  );
};
