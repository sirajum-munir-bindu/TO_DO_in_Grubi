import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { ApiErrorBody } from '../models/api.models';
import { AuthService } from './auth.service';

export function extractApiErrorMessage(err: unknown, fallback = 'An unexpected error occurred.'): string {
  if (err instanceof HttpErrorResponse) {
    const body = err.error as Partial<ApiErrorBody> | null;
    if (body && body.error && typeof body.error.message === 'string') {
      return body.error.message;
    }
    if (err.status === 0) return 'Cannot reach the server. Please check your connection.';
    if (err.status === 403) return 'Access denied.';
  }
  return fallback;
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const isAuthEndpoint =
    req.url.includes('/api/auth/login') ||
    req.url.includes('/api/auth/refresh') ||
    req.url.includes('/api/auth/logout');

  const token = auth.accessToken;
  const authReq =
    token && !isAuthEndpoint
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` }, withCredentials: true })
      : req.clone({ withCredentials: true });

  return next(authReq).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401 && !isAuthEndpoint && auth.accessToken) {
        return auth.refreshAccessToken().pipe(
          switchMap((newToken) => {
            if (!newToken) {
              router.navigate(['/login']);
              return throwError(() => error);
            }
            const retried = req.clone({
              setHeaders: { Authorization: `Bearer ${newToken}` },
              withCredentials: true,
            });
            return next(retried);
          })
        );
      }
      return throwError(() => error);
    })
  );
};
