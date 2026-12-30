import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, catchError, map, of, shareReplay, tap } from 'rxjs';
import { ApiEnvelope, AuthTokenResponse, UserDto } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private accessTokenValue: string | null = null;
  private refreshInFlight$: Observable<string | null> | null = null;

  readonly user = signal<UserDto | null>(null);
  readonly initialized = signal<boolean>(false);
  readonly isAuthenticated = computed(() => this.user() !== null && this.accessTokenValue !== null);

  get accessToken(): string | null {
    return this.accessTokenValue;
  }

  hasRole(role: string): boolean {
    const u = this.user();
    if (!u) return false;
    return u.roles.includes('SUPER_ADMIN') || u.roles.includes(role);
  }

  hasExactRole(role: string): boolean {
    const u = this.user();
    return !!u && u.roles.includes(role);
  }

  hasPermission(code: string): boolean {
    const u = this.user();
    if (!u) return false;
    return u.roles.includes('SUPER_ADMIN') || u.permissions.includes(code);
  }

  defaultDashboardRoute(): string {
    const u = this.user();
    if (!u) return '/login';
    if (u.roles.includes('SUPER_ADMIN')) return '/dashboard/super-admin';
    if (u.roles.includes('ADMIN')) return '/dashboard/admin';
    if (u.roles.includes('PROJECT_MANAGER')) return '/dashboard/manager';
    return '/dashboard/employee';
  }

  bootstrapSession(): Observable<void> {
    if (this.initialized()) return of(void 0);
    return this.refreshAccessToken().pipe(
      map(() => void 0),
      tap(() => this.initialized.set(true))
    );
  }

  login(email: string, password: string): Observable<UserDto> {
    return this.http
      .post<ApiEnvelope<AuthTokenResponse>>('/api/auth/login', { email, password }, { withCredentials: true })
      .pipe(
        tap((res) => {
          this.accessTokenValue = res.data.accessToken;
          this.user.set(res.data.user);
          this.initialized.set(true);
        }),
        map((res) => res.data.user)
      );
  }

  refreshAccessToken(): Observable<string | null> {
    if (this.refreshInFlight$) return this.refreshInFlight$;
    this.refreshInFlight$ = this.http
      .post<ApiEnvelope<AuthTokenResponse>>('/api/auth/refresh', {}, { withCredentials: true })
      .pipe(
        tap((res) => {
          this.accessTokenValue = res.data.accessToken;
          this.user.set(res.data.user);
        }),
        map((res) => res.data.accessToken),
        catchError(() => {
          this.clearSession();
          return of(null);
        }),
        tap({
          next: () => (this.refreshInFlight$ = null),
          error: () => (this.refreshInFlight$ = null),
          complete: () => (this.refreshInFlight$ = null),
        }),
        shareReplay(1)
      );
    return this.refreshInFlight$;
  }

  logout(): Observable<void> {
    return this.http.post('/api/auth/logout', {}, { withCredentials: true }).pipe(
      catchError(() => of(null)),
      tap(() => this.clearSession()),
      map(() => void 0)
    );
  }

  clearSession(): void {
    this.accessTokenValue = null;
    this.user.set(null);
  }
}
