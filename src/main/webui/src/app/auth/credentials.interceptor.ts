import {HttpErrorResponse, HttpInterceptorFn} from '@angular/common/http';
import {inject} from '@angular/core';
import {tap} from 'rxjs';
import {AuthService} from './auth.service';

/**
 * Schickt das Sitzungs-Cookie mit (nötig, wenn Frontend und Backend auf verschiedenen Ports laufen)
 * und setzt den Login-Zustand zurück, sobald das Backend eine Anfrage mit 401 ablehnt.
 */
export const credentialsInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const isAuthRequest = req.url.includes('/j_security_check') || req.url.includes('/auth/');

  return next(req.clone({withCredentials: true})).pipe(
    tap({
      error: (error: unknown) => {
        if (!isAuthRequest && error instanceof HttpErrorResponse && error.status === 401) {
          authService.markLoggedOut();
        }
      }
    })
  );
};
