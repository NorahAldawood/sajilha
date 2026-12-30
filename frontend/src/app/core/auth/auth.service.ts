import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, catchError, firstValueFrom, of, tap } from 'rxjs';
import { Me } from '../models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  readonly me = signal<Me | null>(null);
  readonly checked = signal(false);
  readonly isSignedIn = computed(() => this.me() !== null);
  readonly isGuest = computed(() => this.me()?.role === 'GUEST');

  async init(): Promise<void> {
    try {
      await firstValueFrom(this.http.get('/api/auth/csrf'));
      await firstValueFrom(this.refresh());
    } catch {
      // offline or server starting: the pages show their own error states
    } finally {
      this.checked.set(true);
    }
  }

  refresh(): Observable<Me | null> {
    return this.http.get<Me>('/api/auth/me').pipe(
      tap((me) => this.me.set(me)),
      catchError(() => {
        this.me.set(null);
        return of(null);
      }),
    );
  }

  startGuest(): Observable<Me> {
    return this.http.post<Me>('/api/auth/guest', {}).pipe(tap((me) => this.me.set(me)));
  }

  login(email: string, password: string, mergeGuestData: boolean): Observable<Me> {
    return this.http
      .post<Me>('/api/auth/login', { email, password, mergeGuestData })
      .pipe(tap((me) => this.me.set(me)));
  }

  register(email: string, password: string, displayName: string | null): Observable<Me> {
    return this.http
      .post<Me>('/api/auth/register', { email, password, displayName })
      .pipe(tap((me) => this.me.set(me)));
  }

  logout(): Observable<void> {
    return this.http.post<void>('/api/auth/logout', {}).pipe(tap(() => this.clear()));
  }

  deleteAccount(password: string | null): Observable<void> {
    return this.http
      .delete<void>('/api/auth/account', { body: { password } })
      .pipe(tap(() => this.clear()));
  }

  clear(): void {
    this.me.set(null);
  }
}
