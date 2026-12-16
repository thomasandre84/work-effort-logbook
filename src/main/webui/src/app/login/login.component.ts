import {Component, inject, signal, ChangeDetectionStrategy} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {AuthService} from '../auth/auth.service';

@Component({
  selector: 'app-login',
  imports: [FormsModule, MatFormFieldModule, MatInputModule, MatButtonModule],
  templateUrl: './login.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './login.component.scss'
})
export class LoginComponent {
  private readonly authService = inject(AuthService);

  username = '';
  password = '';
  readonly error = signal<string | null>(null);
  readonly submitting = signal(false);

  submit() {
    if (!this.username || !this.password) {
      this.error.set('Please enter username and password.');
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.authService.login(this.username, this.password).subscribe({
      next: user => {
        this.submitting.set(false);
        if (!user) {
          this.error.set('Login failed.');
        }
        this.password = '';
      },
      error: () => {
        this.submitting.set(false);
        this.password = '';
        this.error.set('Invalid username or password.');
      }
    });
  }
}
