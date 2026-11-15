import {ComponentFixture, TestBed} from '@angular/core/testing';
import {signal} from '@angular/core';
import {of} from 'rxjs';
import {HeaderComponent} from './header.component';
import {AuthService} from '../auth/auth.service';
import {User} from '../auth/user.model';

describe('HeaderComponent', () => {
  let fixture: ComponentFixture<HeaderComponent>;
  const currentUser = signal<User | null>(null);
  let logoutSpy: jasmine.Spy;

  beforeEach(async () => {
    currentUser.set(null);
    logoutSpy = jasmine.createSpy('logout').and.returnValue(of(undefined));
    await TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [{provide: AuthService, useValue: {currentUser, logout: logoutSpy}}]
    }).compileComponents();

    fixture = TestBed.createComponent(HeaderComponent);
    fixture.detectChanges();
  });

  const element = () => fixture.nativeElement as HTMLElement;

  it('shows no user area when logged out', () => {
    expect(element().querySelector('.user')).toBeNull();
  });

  it('shows the username and logs out on click', () => {
    currentUser.set({username: 'alice'});
    fixture.detectChanges();

    expect(element().querySelector('.username')?.textContent).toBe('alice');
    element().querySelector<HTMLButtonElement>('.user button')!.click();
    expect(logoutSpy).toHaveBeenCalled();
  });
});
