import { NgIf } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../services/auth.service';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [NgIf, ReactiveFormsModule],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.css'
})
export class ProfileComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);

  saving = false;
  error = '';
  success = '';

  form = this.fb.nonNullable.group({
    firstName: ['', Validators.required],
    lastName: [''],
    username: [{ value: '', disabled: true }],
    role: [{ value: '', disabled: true }],
    tenantName: [{ value: '', disabled: true }],
    tenantCode: [{ value: '', disabled: true }]
  });

  ngOnInit(): void {
    this.loadSession();
  }

  save(): void {
    if (this.form.controls.firstName.invalid) {
      this.form.controls.firstName.markAsTouched();
      return;
    }
    this.saving = true;
    this.error = '';
    this.success = '';
    const { firstName, lastName } = this.form.getRawValue();
    this.auth.updateProfile(firstName.trim(), lastName.trim()).subscribe({
      next: () => {
        this.saving = false;
        this.success = 'Profile saved';
        this.loadSession();
      },
      error: err => {
        this.saving = false;
        this.error = err?.error?.message || 'Could not save profile';
      }
    });
  }

  private loadSession(): void {
    const session = this.auth.getSession();
    if (!session) {
      return;
    }
    const { firstName, lastName } = this.splitName(session.fullName || session.username);
    this.form.reset({
      firstName,
      lastName,
      username: session.username,
      role: this.formatRole(session.role),
      tenantName: session.tenantName || (session.role === 'PLATFORM_ADMIN' ? 'Platform' : '—'),
      tenantCode: session.tenantCode || '—'
    });
  }

  private formatRole(role: string): string {
    const labels: Record<string, string> = {
      PLATFORM_ADMIN: 'Platform Admin',
      ORG_ADMIN: 'Org Admin',
      MANAGER: 'Manager',
      REGISTRAR: 'Registrar'
    };
    return labels[role] || role.replace(/_/g, ' ');
  }

  private splitName(fullName: string): { firstName: string; lastName: string } {
    const parts = fullName.trim().split(/\s+/).filter(Boolean);
    if (parts.length === 0) {
      return { firstName: '', lastName: '' };
    }
    if (parts.length === 1) {
      return { firstName: parts[0], lastName: '' };
    }
    return { firstName: parts[0], lastName: parts.slice(1).join(' ') };
  }
}
