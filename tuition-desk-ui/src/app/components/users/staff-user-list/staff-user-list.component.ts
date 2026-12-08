import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  FeatureAccess,
  ROLE_LABELS,
  StaffFeatureGrant,
  UserAccount,
  UserRole
} from '../../../models/auth.model';
import { EntitlementFeature } from '../../../models/entitlement.model';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { UserAccountService } from '../../../services/user-account.service';
import { PasswordInputComponent } from '../../../shared/password-input/password-input.component';

type AccessChoice = '' | FeatureAccess;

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
  private readonly toast = inject(ToastService);
  readonly auth = inject(AuthService);

  readonly roleLabels = ROLE_LABELS;

  staff: UserAccount[] = [];
  assignableFeatures: EntitlementFeature[] = [];
  loading = true;
  saving = false;
  savingPermissions = false;
  submitted = false;

  editingUser: UserAccount | null = null;
  /** featureCode → '' | READ | WRITE */
  permissionDraft: Record<string, AccessChoice> = {};

  createForm = this.fb.group({
    username: ['', Validators.required],
    password: ['', [Validators.required, Validators.minLength(6)]],
    fullName: ['']
  });

  ngOnInit(): void {
    this.load();
    this.loadAssignableFeatures();
  }

  load(): void {
    this.loading = true;
    this.users.list().subscribe({
      next: (list) => {
        this.staff = list;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.toast.error(err?.error?.message || 'Could not load staff users');
      }
    });
  }

  loadAssignableFeatures(): void {
    this.users.listAssignableFeatures().subscribe({
      next: (features) => {
        this.assignableFeatures = features;
      },
      error: () => {
        this.assignableFeatures = [];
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
    if (this.createForm.invalid) {
      return;
    }

    this.saving = true;
    const value = this.createForm.getRawValue();
    const permissions = this.collectGrants(this.permissionDraft);
    this.users
      .create({
        username: (value.username || '').trim(),
        password: value.password || '',
        fullName: (value.fullName || '').trim() || undefined,
        role: 'STAFF',
        permissions: permissions.length ? permissions : undefined
      })
      .subscribe({
        next: () => {
          this.saving = false;
          this.submitted = false;
          this.toast.success('Staff user created');
          this.createForm.reset({ username: '', password: '', fullName: '' });
          this.permissionDraft = {};
          this.load();
        },
        error: (err) => {
          this.saving = false;
          this.toast.error(err?.error?.message || 'Could not create user');
        }
      });
  }

  openPermissions(user: UserAccount): void {
    if (!user.id || user.role !== 'STAFF') {
      return;
    }
    this.editingUser = user;
    this.permissionDraft = {};
    this.users.getPermissions(user.id).subscribe({
      next: (grants) => {
        this.permissionDraft = this.toDraft(grants);
      },
      error: (err) => {
        this.toast.error(err?.error?.message || 'Could not load permissions');
        this.editingUser = null;
      }
    });
  }

  cancelPermissions(): void {
    this.editingUser = null;
    this.permissionDraft = {};
  }

  savePermissions(): void {
    if (!this.editingUser?.id) {
      return;
    }
    this.savingPermissions = true;
    this.users.setPermissions(this.editingUser.id, this.collectGrants(this.permissionDraft)).subscribe({
      next: () => {
        this.savingPermissions = false;
        this.toast.success(`Permissions updated for ${this.editingUser?.username}`);
        this.editingUser = null;
        this.permissionDraft = {};
      },
      error: (err) => {
        this.savingPermissions = false;
        this.toast.error(err?.error?.message || 'Could not save permissions');
      }
    });
  }

  setAccess(code: string, value: string): void {
    this.permissionDraft[code] = (value as AccessChoice) || '';
  }

  accessFor(code: string): AccessChoice {
    return this.permissionDraft[code] || '';
  }

  isSelf(user: UserAccount): boolean {
    return !!user.id && user.id === this.auth.getSession()?.userId;
  }

  deactivate(user: UserAccount): void {
    if (!user.id || user.status === 'INACTIVE') {
      return;
    }
    if (user.id === this.auth.getSession()?.userId) {
      this.toast.error('You cannot deactivate your own account');
      return;
    }
    this.users.deactivate(user.id).subscribe({
      next: () => {
        this.toast.success(`${user.username} deactivated`);
        this.load();
      },
      error: (err) => {
        this.toast.error(err?.error?.message || 'Could not deactivate user');
      }
    });
  }

  private toDraft(grants: StaffFeatureGrant[]): Record<string, AccessChoice> {
    const draft: Record<string, AccessChoice> = {};
    for (const grant of grants) {
      draft[grant.featureCode] = grant.access;
    }
    return draft;
  }

  private collectGrants(draft: Record<string, AccessChoice>): StaffFeatureGrant[] {
    return Object.entries(draft)
      .filter(([, access]) => access === 'READ' || access === 'WRITE')
      .map(([featureCode, access]) => ({ featureCode, access: access as FeatureAccess }));
  }
}
