import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  ROLE_LABELS,
  TENANT_ASSIGNABLE_ROLES,
  UserAccount,
  UserRole
} from '../../../models/auth.model';
import { AuthService } from '../../../services/auth.service';
import { UserAccountService } from '../../../services/user-account.service';
import { PasswordInputComponent } from '../../../shared/password-input/password-input.component';

@Component({
  selector: 'app-staff-user-list',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, PasswordInputComponent],
  templateUrl: './staff-user-list.component.html',
  styleUrl: './staff-user-list.component.css'
})
export class StaffUserListComponent implements OnInit {
  private readonly users = inject(UserAccountService);
  private readonly fb = inject(FormBuilder);
  readonly auth = inject(AuthService);

  readonly roles = TENANT_ASSIGNABLE_ROLES;
  readonly roleLabels = ROLE_LABELS;

  staff: UserAccount[] = [];
  loading = true;
  saving = false;
  submitted = false;
  errorMessage = '';
  successMessage = '';

  createForm = this.fb.group({
    username: ['', Validators.required],
    password: ['', [Validators.required, Validators.minLength(6)]],
    fullName: [''],
    role: ['MANAGER' as UserRole, Validators.required]
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.errorMessage = '';
    this.users.list().subscribe({
      next: (list) => {
        this.staff = list;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.errorMessage = err?.error?.message || 'Could not load staff users';
      }
    });
  }

  labelFor(role: string | undefined): string {
    if (!role) {
      return '—';
    }
    return this.roleLabels[role as UserRole] || role.replace(/_/g, ' ');
  }

  onCreate(): void {
    this.submitted = true;
    this.errorMessage = '';
    this.successMessage = '';
    if (this.createForm.invalid) {
      return;
    }

    this.saving = true;
    const value = this.createForm.getRawValue();
    this.users
      .create({
        username: (value.username || '').trim(),
        password: value.password || '',
        fullName: (value.fullName || '').trim() || undefined,
        role: value.role || 'MANAGER'
      })
      .subscribe({
        next: () => {
          this.saving = false;
          this.submitted = false;
          this.successMessage = 'Staff user created';
          this.createForm.reset({ username: '', password: '', fullName: '', role: 'MANAGER' });
          this.load();
        },
        error: (err) => {
          this.saving = false;
          this.errorMessage = err?.error?.message || 'Could not create user';
        }
      });
  }

  isSelf(user: UserAccount): boolean {
    return !!user.id && user.id === this.auth.getSession()?.userId;
  }

  onRoleChange(user: UserAccount, role: string): void {
    if (!user.id || user.role === role || this.isSelf(user)) {
      if (this.isSelf(user)) {
        this.errorMessage = 'You cannot change your own role';
        this.load();
      }
      return;
    }
    this.errorMessage = '';
    this.successMessage = '';
    this.users.update(user.id, { role }).subscribe({
      next: () => {
        this.successMessage = `Updated role for ${user.username}`;
        this.load();
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Could not update role';
        this.load();
      }
    });
  }

  deactivate(user: UserAccount): void {
    if (!user.id || user.status === 'INACTIVE') {
      return;
    }
    if (user.id === this.auth.getSession()?.userId) {
      this.errorMessage = 'You cannot deactivate your own account';
      return;
    }
    this.errorMessage = '';
    this.users.deactivate(user.id).subscribe({
      next: () => {
        this.successMessage = `${user.username} deactivated`;
        this.load();
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Could not deactivate user';
      }
    });
  }
}
