import {computed, inject, Injectable, signal} from '@angular/core';
import {HttpClient, HttpParameterCodec, HttpParams} from '@angular/common/http';
import {catchError, finalize, map, Observable, of, switchMap, tap} from 'rxjs';
import {environment} from '../../environments/environment';
import {type User} from './user.model';

/**
 * Kodiert alle Sonderzeichen. Der Standard-Codec von Angular lässt u. a. '+' unkodiert,
 * das der Server in Formulardaten als Leerzeichen liest – Passwörter mit '+' würden scheitern.
 */
const strictFormCodec: HttpParameterCodec = {
  encodeKey: key => encodeURIComponent(key),
  encodeValue: value => encodeURIComponent(value),
  decodeKey: key => decodeURIComponent(key),
  decodeValue: value => decodeURIComponent(value)
};

/**
 * Sitzungsverwaltung gegen die Quarkus-Form-Authentifizierung.
 * Die Sitzung steckt in einem HttpOnly-Cookie; der Client kennt nur den Benutzernamen.
 */
@Injectable({providedIn: 'root'})
export class AuthService {
  private readonly httpClient = inject(HttpClient);
  private readonly backendUrl = environment.apiUrl;

  private readonly user = signal<User | null>(null);
  private readonly checked = signal(false);

  readonly currentUser = this.user.asReadonly();
  readonly sessionChecked = this.checked.asReadonly();
  readonly isAuthenticated = computed(() => this.user() !== null);

  /** Fragt das Backend nach dem angemeldeten Benutzer; ohne gültige Sitzung → null. */
  checkSession(): Observable<User | null> {
    return this.httpClient.get<User>(`${this.backendUrl}/auth/me`).pipe(
      catchError(() => of(null)),
      tap(user => {
        this.user.set(user);
        this.checked.set(true);
      })
    );
  }

  /** Meldet an; Fehler (z. B. 401 bei falschem Passwort) werden an den Aufrufer weitergereicht. */
  login(username: string, password: string): Observable<User | null> {
    const body = new HttpParams({encoder: strictFormCodec})
      .set('j_username', username)
      .set('j_password', password);
    return this.httpClient.post(`${this.backendUrl}/j_security_check`, body, {responseType: 'text'}).pipe(
      switchMap(() => this.checkSession())
    );
  }

  /** Meldet ab. Der lokale Zustand wird auch dann zurückgesetzt, wenn der Request fehlschlägt. */
  logout(): Observable<void> {
    return this.httpClient.post<void>(`${this.backendUrl}/auth/logout`, null).pipe(
      map(() => undefined),
      catchError(() => of(undefined)),
      finalize(() => this.markLoggedOut())
    );
  }

  /** Lokalen Zustand verwerfen, z. B. wenn das Backend mit 401 antwortet (Sitzung abgelaufen). */
  markLoggedOut(): void {
    this.user.set(null);
    this.checked.set(true);
  }
}
