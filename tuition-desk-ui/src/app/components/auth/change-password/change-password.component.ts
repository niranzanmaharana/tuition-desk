import { NgIf } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { PasswordInputComponent } from '../../../shared/password-input/password-input.component';

@Component({
  selector: 'app-change-password',
  standalone: true,
  imports: [NgIf, ReactiveFormsModule, PasswordInputComponent],
  templateUrl: './change-password.component.html',
  styleUrl: './change-password.component.css'
})
export class ChangePasswordComponent {
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  saving = false;

  form = this.fb.nonNullable.group({
    currentPassword: ['', Validators.required],
    newPassword: ['', [Validators.required, Validators.minLength(6)]],
    confirmPassword: ['', Validators.required]
  });

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { currentPassword, newPassword, confirmPassword } = this.form.getRawValue();
    if (newPassword !== confirmPassword) {
      this.toast.error('New passwords do not match');
      return;
    }

    this.saving = true;
    this.auth.changePassword(currentPassword, newPassword).subscribe({
      next: () => {
        this.saving = false;
        this.toast.success('Password updated successfully');
        this.form.reset({
          currentPassword: '',
          newPassword: '',
          confirmPassword: ''
        });
      },
      error: err => {
        this.saving = false;
        this.toast.error(err?.error?.message || 'Could not change password');
      }
    });
  }
}
