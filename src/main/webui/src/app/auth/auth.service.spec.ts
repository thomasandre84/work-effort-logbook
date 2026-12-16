import {TestBed} from '@angular/core/testing';
import {provideHttpClient, withXhr} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {AuthService} from './auth.service';
import {environment} from '../../environments/environment';

describe('AuthService', () => {
  const api = environment.apiUrl;
  let service: AuthService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withXhr()), provideHttpClientTesting()]
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('is not authenticated and session not checked initially', () => {
    expect(service.isAuthenticated()).toBeFalse();
    expect(service.sessionChecked()).toBeFalse();
  });

  it('checkSession sets the current user when the backend knows the session', () => {
    service.checkSession().subscribe();

    httpMock.expectOne(`${api}/auth/me`).flush({username: 'alice'});

    expect(service.currentUser()).toEqual({username: 'alice'});
    expect(service.isAuthenticated()).toBeTrue();
    expect(service.sessionChecked()).toBeTrue();
  });

  it('checkSession treats 401 as logged out', () => {
    let result: unknown = 'not called';
    service.checkSession().subscribe(user => result = user);

    httpMock.expectOne(`${api}/auth/me`).flush(null, {status: 401, statusText: 'Unauthorized'});

    expect(result).toBeNull();
    expect(service.isAuthenticated()).toBeFalse();
    expect(service.sessionChecked()).toBeTrue();
  });

  it('login posts form-encoded credentials and then loads the user', () => {
    service.login('alice', 'p+ss&w=rd@').subscribe();

    const loginReq = httpMock.expectOne(`${api}/j_security_check`);
    expect(loginReq.request.method).toBe('POST');
    expect(loginReq.request.serializeBody()).toBe('j_username=alice&j_password=p%2Bss%26w%3Drd%40');
    expect(loginReq.request.detectContentTypeHeader()).toContain('application/x-www-form-urlencoded');
    loginReq.flush('');

    httpMock.expectOne(`${api}/auth/me`).flush({username: 'alice'});
    expect(service.currentUser()?.username).toBe('alice');
  });

  it('login propagates 401 and stays logged out', () => {
    let failed = false;
    service.login('alice', 'wrong').subscribe({error: () => failed = true});

    httpMock.expectOne(`${api}/j_security_check`).flush('', {status: 401, statusText: 'Unauthorized'});

    expect(failed).toBeTrue();
    expect(service.isAuthenticated()).toBeFalse();
  });

  it('logout clears the user', () => {
    service.checkSession().subscribe();
    httpMock.expectOne(`${api}/auth/me`).flush({username: 'alice'});

    service.logout().subscribe();
    const req = httpMock.expectOne(`${api}/auth/logout`);
    expect(req.request.method).toBe('POST');
    req.flush(null, {status: 204, statusText: 'No Content'});

    expect(service.isAuthenticated()).toBeFalse();
  });

  it('logout clears the user even if the request fails', () => {
    service.checkSession().subscribe();
    httpMock.expectOne(`${api}/auth/me`).flush({username: 'alice'});

    let errored = false;
    service.logout().subscribe({error: () => errored = true});
    httpMock.expectOne(`${api}/auth/logout`).flush(null, {status: 401, statusText: 'Unauthorized'});

    expect(errored).toBeFalse();
    expect(service.isAuthenticated()).toBeFalse();
  });
});
