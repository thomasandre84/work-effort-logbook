import {TestBed} from '@angular/core/testing';
import {HttpClient, provideHttpClient, withInterceptors, withXhr} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {credentialsInterceptor} from './credentials.interceptor';
import {AuthService} from './auth.service';

describe('credentialsInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let authService: jasmine.SpyObj<AuthService>;

  beforeEach(() => {
    authService = jasmine.createSpyObj<AuthService>('AuthService', ['markLoggedOut']);
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withXhr(), withInterceptors([credentialsInterceptor])),
        provideHttpClientTesting(),
        {provide: AuthService, useValue: authService}
      ]
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('sends credentials (session cookie) with every request', () => {
    http.get('/works').subscribe();
    const req = httpMock.expectOne('/works');
    expect(req.request.withCredentials).toBeTrue();
    req.flush([]);
  });

  it('marks the user as logged out when an API call returns 401', () => {
    http.get('/works').subscribe({error: () => undefined});
    httpMock.expectOne('/works').flush(null, {status: 401, statusText: 'Unauthorized'});
    expect(authService.markLoggedOut).toHaveBeenCalled();
  });

  it('does not react to 401 from the login itself', () => {
    http.post('/j_security_check', '').subscribe({error: () => undefined});
    httpMock.expectOne('/j_security_check').flush(null, {status: 401, statusText: 'Unauthorized'});
    expect(authService.markLoggedOut).not.toHaveBeenCalled();
  });

  it('does not react to other errors', () => {
    http.get('/works').subscribe({error: () => undefined});
    httpMock.expectOne('/works').flush(null, {status: 500, statusText: 'Server Error'});
    expect(authService.markLoggedOut).not.toHaveBeenCalled();
  });
});
