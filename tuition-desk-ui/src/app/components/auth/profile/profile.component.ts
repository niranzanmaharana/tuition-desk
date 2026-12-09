import { NgIf } from '@angular/common';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { StudentAvatarComponent } from '../../../shared/student-avatar/student-avatar.component';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [NgIf, ReactiveFormsModule, StudentAvatarComponent],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.css'
})
export class ProfileComponent implements OnInit, OnDestroy {
  readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  saving = false;
  uploadingPhoto = false;
  photoUrl: string | null = null;
  private previewObjectUrl: string | null = null;

  form = this.fb.nonNullable.group({
    firstName: ['', Validators.required],
    lastName: [''],
    contactNumber: [''],
    email: ['', Validators.email],
    address: [''],
    username: [{ value: '', disabled: true }],
    role: [{ value: '', disabled: true }],
    designationName: [{ value: '', disabled: true }],
    tenantName: [{ value: '', disabled: true }],
    tenantCode: [{ value: '', disabled: true }]
  });

  get isStaff(): boolean {
    return this.auth.isStaff();
  }

  get showDesignation(): boolean {
    return this.isStaff;
  }

  get canEditName(): boolean {
    return !this.isStaff;
  }

  get displayPhotoUrl(): string | null {
    return this.previewObjectUrl || this.photoUrl;
  }

  get previewName(): string {
    const { firstName, lastName } = this.form.getRawValue();
    return [firstName, lastName].map(v => v.trim()).filter(Boolean).join(' ')
      || this.auth.getSession()?.fullName
      || this.auth.getSession()?.username
      || '';
  }

  ngOnInit(): void {
    this.loadSession();
    this.auth.refreshSession().subscribe({
      next: () => this.loadSession(),
      error: () => {
        /* keep cached session fields if refresh fails */
      }
    });
  }

  ngOnDestroy(): void {
    this.revokePreview();
  }

  save(): void {
    if (this.canEditName && this.form.controls.firstName.invalid) {
      this.form.controls.firstName.markAsTouched();
      return;
    }
    if (this.form.controls.email.invalid) {
      this.form.controls.email.markAsTouched();
      return;
    }

    this.saving = true;
    const raw = this.form.getRawValue();
    this.auth
      .updateProfile({
        firstName: this.canEditName ? raw.firstName.trim() : undefined,
        lastName: this.canEditName ? raw.lastName.trim() : undefined,
        contactNumber: raw.contactNumber.trim(),
        email: raw.email.trim(),
        address: raw.address.trim()
      })
      .subscribe({
        next: () => {
          this.saving = false;
          this.toast.success('Profile saved');
          this.loadSession();
        },
        error: err => {
          this.saving = false;
          this.toast.error(err?.error?.message || 'Could not save profile');
        }
      });
  }

  onPhotoSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) {
      return;
    }
    if (file.size > 2 * 1024 * 1024) {
      this.toast.error('Photo must be 2 MB or smaller');
      return;
    }
    if (!/^image\/(png|jpe?g|webp|gif)$/i.test(file.type)) {
      this.toast.error('Photo must be a PNG, JPEG, WEBP, or GIF image');
      return;
    }

    this.revokePreview();
    this.previewObjectUrl = URL.createObjectURL(file);
    this.uploadingPhoto = true;
    this.auth.uploadPhoto(file).subscribe({
      next: session => {
        this.uploadingPhoto = false;
        this.revokePreview();
        this.photoUrl = session.photoUrl || null;
        this.toast.success('Profile photo updated');
      },
      error: err => {
        this.uploadingPhoto = false;
        this.revokePreview();
        this.toast.error(err?.error?.message || 'Could not upload photo');
      }
    });
  }

  removePhoto(): void {
    if (!this.photoUrl && !this.previewObjectUrl) {
      return;
    }
    this.uploadingPhoto = true;
    this.auth.clearPhoto().subscribe({
      next: () => {
        this.uploadingPhoto = false;
        this.revokePreview();
        this.photoUrl = null;
        this.toast.success('Profile photo removed');
      },
      error: err => {
        this.uploadingPhoto = false;
        this.toast.error(err?.error?.message || 'Could not remove photo');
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
      contactNumber: session.contactNumber || '',
      email: session.email || '',
      address: session.address || '',
      username: session.username,
      role: this.formatRole(session.role),
      designationName: session.designationName?.trim() || '—',
      tenantName: session.tenantName || (session.role === 'PLATFORM_ADMIN' ? 'Platform' : '—'),
      tenantCode: session.tenantCode || '—'
    });

    if (this.isStaff) {
      this.form.controls.firstName.disable({ emitEvent: false });
      this.form.controls.lastName.disable({ emitEvent: false });
    } else {
      this.form.controls.firstName.enable({ emitEvent: false });
      this.form.controls.lastName.enable({ emitEvent: false });
    }

    this.photoUrl = session.photoUrl || null;
  }

  private revokePreview(): void {
    if (this.previewObjectUrl) {
      URL.revokeObjectURL(this.previewObjectUrl);
      this.previewObjectUrl = null;
    }
  }

  private formatRole(role: string): string {
    const labels: Record<string, string> = {
      PLATFORM_ADMIN: 'Platform Admin',
      ORG_ADMIN: 'Org Admin',
      STAFF: 'Staff'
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
