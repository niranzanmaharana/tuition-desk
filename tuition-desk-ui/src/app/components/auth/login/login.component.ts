import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { PasswordInputComponent } from '../../../shared/password-input/password-input.component';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, PasswordInputComponent],
  templateUrl: './login.component.html',
  styleUrl: './login.component.css'
})
export class LoginComponent {
  private fb = inject(FormBuilder);
  private auth = inject(AuthService);
  private router = inject(Router);
  private toast = inject(ToastService);

  loading = false;
  rememberMe = false;

  form = this.fb.nonNullable.group({
    username: ['', Validators.required],
    password: ['', Validators.required]
  });

  unlockField(event: FocusEvent): void {
    const input = event.target as HTMLInputElement | null;
    input?.removeAttribute('readonly');
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading = true;
    const value = this.form.getRawValue();
    this.auth.login({
      username: value.username.trim(),
      password: value.password
    }, this.rememberMe).subscribe({
      next: session => {
        this.loading = false;
        this.router.navigateByUrl(session.role === 'PLATFORM_ADMIN' ? '/tenants' : '/dashboard');
      },
      error: err => {
        this.loading = false;
        this.toast.error(err?.error?.message || 'Login failed');
      }
    });
  }
}
