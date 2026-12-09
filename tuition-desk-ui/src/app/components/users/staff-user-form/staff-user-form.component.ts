import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { of } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import { Designation } from '../../../models/designation.model';
import { AuthService } from '../../../services/auth.service';
import { DesignationService } from '../../../services/designation.service';
import { ToastService } from '../../../services/toast.service';
import { UserAccountService } from '../../../services/user-account.service';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { PasswordInputComponent } from '../../../shared/password-input/password-input.component';

@Component({
  selector: 'app-staff-user-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, PasswordInputComponent, DateInputComponent],
  templateUrl: './staff-user-form.component.html',
  styleUrl: './staff-user-form.component.css'
})
export class StaffUserFormComponent implements OnInit {
  private readonly users = inject(UserAccountService);
  private readonly designationApi = inject(DesignationService);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  readonly auth = inject(AuthService);

  submitted = false;
  saving = false;
  loading = false;
  isEdit = false;
  userId: number | null = null;
  staffCode: string | null = null;
  designations: Designation[] = [];

  staffForm = this.fb.group({
    username: ['', Validators.required],
    password: ['', [Validators.minLength(6)]],
    fullName: [''],
    status: ['ACTIVE'],
    designationId: [null as number | null, Validators.required],
    contactNumber: [''],
    email: ['', Validators.email],
    address: [''],
    joinDate: [''],
    qualification: [''],
    monthlySalary: [null as number | null, Validators.min(0)]
  });

  get salaryEntitled(): boolean {
    return this.auth.hasFeature(this.auth.features.FEATURE_SALARY_RECORD);
  }

  ngOnInit(): void {
    this.loadDesignations();
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.isEdit = true;
      this.userId = Number(idParam);
      this.staffForm.get('username')?.disable();
      this.loadUser(this.userId);
      return;
    }
    this.staffForm.get('password')?.setValidators([Validators.required, Validators.minLength(6)]);
    this.staffForm.get('password')?.updateValueAndValidity();
  }

  loadDesignations(): void {
    this.designationApi.list(true).subscribe({
      next: (list) => {
        this.designations = list;
      },
      error: () => {
        this.designations = [];
      }
    });
  }

  loadUser(id: number): void {
    this.loading = true;
    this.users.list().subscribe({
      next: (list) => {
        const found = list.find((u) => u.id === id && u.role === 'STAFF');
        if (!found) {
          this.loading = false;
          this.toast.error('Staff user not found');
          this.router.navigate(['/users']);
          return;
        }
        this.staffForm.patchValue({
          username: found.username,
          fullName: found.fullName || '',
          status: found.status || 'ACTIVE',
          password: '',
          designationId: found.designationId ?? null,
          contactNumber: found.contactNumber || '',
          email: found.email || '',
          address: found.address || '',
          joinDate: found.joinDate || '',
          qualification: found.qualification || '',
          monthlySalary: found.monthlySalary ?? null
        });
        this.staffCode = found.staffCode || null;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.toast.error(err?.error?.message || 'Could not load staff user');
        this.router.navigate(['/users']);
      }
    });
  }

  onSubmit(): void {
    this.submitted = true;
    if (this.staffForm.invalid) {
      return;
    }
    if (!this.auth.canWriteFeature(this.auth.features.FEATURE_STAFF_USERS)) {
      this.toast.error(
        this.isEdit
          ? 'You do not have permission to update staff'
          : 'You do not have permission to create staff'
      );
      return;
    }

    this.saving = true;
    if (this.isEdit && this.userId != null) {
      this.saveEdit(this.userId);
      return;
    }
    this.saveCreate();
  }

  private profilePayload() {
    const value = this.staffForm.getRawValue();
    const salaryRaw = value.monthlySalary;
    return {
      fullName: (value.fullName || '').trim() || undefined,
      contactNumber: (value.contactNumber || '').trim() || undefined,
      email: (value.email || '').trim() || undefined,
      address: (value.address || '').trim() || undefined,
      joinDate: value.joinDate || undefined,
      qualification: (value.qualification || '').trim() || undefined,
      monthlySalary:
        salaryRaw === null || salaryRaw === undefined || (salaryRaw as unknown) === ''
          ? undefined
          : Number(salaryRaw)
    };
  }

  private saveCreate(): void {
    const value = this.staffForm.getRawValue();
    this.users
      .create({
        username: (value.username || '').trim(),
        password: value.password || '',
        role: 'STAFF',
        designationId: value.designationId,
        ...this.profilePayload()
      })
      .subscribe({
        next: () => {
          this.saving = false;
          this.toast.success('Staff user created');
          this.router.navigate(['/users']);
        },
        error: (err) => {
          this.saving = false;
          this.toast.error(err?.error?.message || 'Could not create user');
        }
      });
  }

  private saveEdit(userId: number): void {
    const value = this.staffForm.getRawValue();
    const password = (value.password || '').trim();
    const payload = {
      status: value.status || 'ACTIVE',
      role: 'STAFF' as const,
      designationId: value.designationId,
      ...this.profilePayload()
    };

    this.users
      .update(userId, payload)
      .pipe(
        switchMap(() =>
          password
            ? this.users.resetPassword(userId, password).pipe(switchMap(() => of(null)))
            : of(null)
        )
      )
      .subscribe({
        next: () => {
          this.saving = false;
          this.toast.success('Staff user updated');
          this.router.navigate(['/users']);
        },
        error: (err) => {
          this.saving = false;
          this.toast.error(err?.error?.message || 'Could not update user');
        }
      });
  }
}
