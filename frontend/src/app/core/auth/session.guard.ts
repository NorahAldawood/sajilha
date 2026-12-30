import { inject } from '@angular/core';
import { CanActivateFn, Router, UrlTree } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService } from './auth.service';

async function requireSession(url: string): Promise<true | UrlTree> {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.me()) {
    await firstValueFrom(auth.refresh());
  }
  return auth.me() ? true : router.createUrlTree(['/'], { queryParams: { returnUrl: url } });
}

export const sessionGuard: CanActivateFn = (_route, state) => requireSession(state.url);

export const adminGuard: CanActivateFn = async (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const base = await requireSession(state.url);
  if (base !== true) {
    return base;
  }
  return auth.me()?.admin ? true : router.createUrlTree(['/not-found']);
};

export const registeredGuard: CanActivateFn = async (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const base = await requireSession(state.url);
  if (base !== true) {
    return base;
  }
  return auth.isGuest() ? router.createUrlTree(['/register']) : true;
};
