import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Tenant, UserAccount } from '../../../models/auth.model';
import { TenantService } from '../../../services/tenant.service';
import { PasswordInputComponent } from '../../../shared/password-input/password-input.component';

@Component({
  selector: 'app-tenant-admins',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, PasswordInputComponent],
  templateUrl: './tenant-admins.component.html',
  styleUrl: './tenant-admins.component.css'
})
export class TenantAdminsComponent implements OnInit {
  private readonly tenantService = inject(TenantService);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);

  tenantId: number | null = null;
  tenant: Tenant | null = null;
  admins: UserAccount[] = [];
  loading = true;
  creating = false;
  submitted = false;
  errorMessage = '';
  successMessage = '';

  createForm = this.fb.group({
    username: ['admin', Validators.required],
    password: ['', [Validators.required, Validators.minLength(6)]],
    fullName: ['']
  });

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (!idParam) {
      this.loading = false;
      this.errorMessage = 'Institute not found';
      return;
    }
    this.tenantId = Number(idParam);
    this.load();
  }

  get hasAdmins(): boolean {
    return this.admins.length > 0;
  }

  load(): void {
    if (!this.tenantId) {
      return;
    }
    this.loading = true;
    this.errorMessage = '';
    this.tenantService.get(this.tenantId).subscribe({
      next: tenant => {
        this.tenant = tenant;
        this.tenantService.listAdmins(this.tenantId!).subscribe({
          next: admins => {
            this.admins = admins;
            this.loading = false;
          },
          error: err => {
            this.loading = false;
            this.errorMessage = err?.error?.message || 'Could not load admins';
          }
        });
      },
      error: err => {
        this.loading = false;
        this.errorMessage = err?.error?.message || 'Could not load institute';
      }
    });
  }

  onCreate(): void {
    if (!this.tenantId) {
      return;
    }
    this.submitted = true;
    this.errorMessage = '';
    this.successMessage = '';
    if (this.createForm.invalid) {
      return;
    }

    this.creating = true;
    const value = this.createForm.getRawValue();
    this.tenantService.createAdmin(this.tenantId, {
      username: (value.username || '').trim(),
      password: value.password || '',
      fullName: (value.fullName || '').trim() || undefined
    }).subscribe({
      next: () => {
        this.creating = false;
        this.submitted = false;
        this.successMessage = 'Tenant admin created';
        this.createForm.reset({ username: 'admin', password: '', fullName: '' });
        this.load();
      },
      error: err => {
        this.creating = false;
        this.errorMessage = err?.error?.message || 'Could not create admin';
      }
    });
  }
}
