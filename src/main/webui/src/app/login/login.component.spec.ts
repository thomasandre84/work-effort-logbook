import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideNoopAnimations} from '@angular/platform-browser/animations';
import {of, throwError} from 'rxjs';
import {LoginComponent} from './login.component';
import {AuthService} from '../auth/auth.service';

describe('LoginComponent', () => {
  let fixture: ComponentFixture<LoginComponent>;
  let component: LoginComponent;
  let authService: jasmine.SpyObj<AuthService>;

  beforeEach(async () => {
    authService = jasmine.createSpyObj<AuthService>('AuthService', ['login']);
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideNoopAnimations(), {provide: AuthService, useValue: authService}]
    }).compileComponents();

    fixture = TestBed.createComponent(LoginComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  function errorText(): string | undefined {
    fixture.detectChanges();
    return (fixture.nativeElement as HTMLElement).querySelector('.error')?.textContent?.trim();
  }

  it('calls login with the entered credentials', () => {
    authService.login.and.returnValue(of({username: 'alice'}));
    component.username = 'alice';
    component.password = 'secret';

    component.submit();

    expect(authService.login).toHaveBeenCalledWith('alice', 'secret');
    expect(errorText()).toBeUndefined();
    expect(component.submitting()).toBeFalse();
  });

  it('shows an error and clears the password on invalid credentials', () => {
    authService.login.and.returnValue(throwError(() => ({status: 401})));
    component.username = 'alice';
    component.password = 'wrong';

    component.submit();

    expect(errorText()).toBe('Invalid username or password.');
    expect(component.password).toBe('');
    expect(component.submitting()).toBeFalse();
  });

  it('does not call the backend with empty fields', () => {
    component.submit();

    expect(authService.login).not.toHaveBeenCalled();
    expect(errorText()).toBe('Please enter username and password.');
  });
});
