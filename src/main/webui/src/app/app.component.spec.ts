import {TestBed} from '@angular/core/testing';
import {provideHttpClient, withXhr} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {provideNoopAnimations} from '@angular/platform-browser/animations';
import {AppComponent} from './app.component';
import {environment} from '../environments/environment';

describe('AppComponent', () => {
  const api = environment.apiUrl;
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [provideHttpClient(withXhr()), provideHttpClientTesting(), provideNoopAnimations()]
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  function render() {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('shows the login form and loads no works when not logged in', () => {
    const fixture = render();

    httpMock.expectOne(`${api}/auth/me`).flush(null, {status: 401, statusText: 'Unauthorized'});
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('app-login')).not.toBeNull();
    expect(el.querySelector('#workName')).toBeNull();
    httpMock.expectNone(`${api}/works`);
  });

  it('loads and shows only the works returned for the logged-in user', () => {
    const fixture = render();

    httpMock.expectOne(`${api}/auth/me`).flush({username: 'alice'});
    fixture.detectChanges();

    httpMock.expectOne(`${api}/works`).flush([{id: '1', name: 'Project A', status: 'IN_PROGRESS'}]);
    httpMock.expectOne(`${api}/works/status`).flush(['IN_PROGRESS', 'PAUSED']);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('app-login')).toBeNull();
    expect(el.querySelectorAll('app-work').length).toBe(1);
    expect(el.textContent).toContain('Project A');
  });
});
