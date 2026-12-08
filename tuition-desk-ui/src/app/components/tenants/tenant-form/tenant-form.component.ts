import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { resolveAssetUrl } from '../../../core/api-base';
import { Tenant } from '../../../models/auth.model';
import { TenantService } from '../../../services/tenant.service';

@Component({
  selector: 'app-tenant-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './tenant-form.component.html',
  styleUrl: './tenant-form.component.css'
})
export class TenantFormComponent implements OnInit {
  private readonly tenantService = inject(TenantService);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  isEdit = false;
  tenantId: number | null = null;
  tenant: Tenant | null = null;
  submitted = false;
  loading = false;
  uploadingLogo = false;
  errorMessage = '';
  successMessage = '';
  previewUrl: string | null = null;

  tenantForm = this.fb.group({
    name: ['', Validators.required],
    code: [{ value: '', disabled: true }],
    status: ['ACTIVE'],
    address: [''],
    city: [''],
    email: ['', Validators.email],
    contactNumber: [''],
    website: ['']
  });

  ngOnInit(): void {
    const navMessage = history.state?.['message'] as string | undefined;
    if (navMessage) {
      this.successMessage = navMessage;
      history.replaceState({}, '');
    }

    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.isEdit = true;
      this.tenantId = Number(idParam);
      this.loadTenant(this.tenantId);
    }
  }

  loadTenant(id: number): void {
    this.loading = true;
    this.errorMessage = '';
    this.tenantService.get(id).subscribe({
      next: tenant => {
        this.tenant = tenant;
        this.tenantForm.patchValue({
          name: tenant.name || '',
          code: tenant.code || '',
          status: tenant.status || 'ACTIVE',
          address: tenant.address || '',
          city: tenant.city || '',
          email: tenant.email || '',
          contactNumber: tenant.contactNumber || '',
          website: tenant.website || ''
        });
        this.previewUrl = resolveAssetUrl(tenant.logoUrl);
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.errorMessage = err?.error?.message || 'Could not load institute';
      }
    });
  }

  onSubmit(): void {
    this.submitted = true;
    this.errorMessage = '';
    this.successMessage = '';
    if (this.tenantForm.invalid) {
      return;
    }

    this.loading = true;
    const value = this.tenantForm.getRawValue();
    const payload = {
      name: (value.name || '').trim(),
      status: value.status || 'ACTIVE',
      address: (value.address || '').trim(),
      city: (value.city || '').trim(),
      email: (value.email || '').trim(),
      contactNumber: (value.contactNumber || '').trim(),
      website: (value.website || '').trim()
    };

    if (this.isEdit && this.tenantId) {
      this.tenantService.update(this.tenantId, payload).subscribe({
        next: updated => {
          this.tenant = updated;
          this.loading = false;
          this.successMessage = 'Institute details saved';
        },
        error: err => {
          this.loading = false;
          this.errorMessage = err?.error?.message || 'Could not save institute';
        }
      });
      return;
    }

    this.tenantService.create({ ...payload, code: '' }).subscribe({
      next: created => {
        this.loading = false;
        this.router.navigate(['/tenants', created.id, 'edit'], {
          state: { message: `Institute created · code ${created.code}` }
        });
      },
      error: err => {
        this.loading = false;
        this.errorMessage = err?.error?.message || 'Could not create institute';
      }
    });
  }

  onLogoSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file || !this.tenantId) {
      return;
    }
    this.uploadingLogo = true;
    this.errorMessage = '';
    this.successMessage = '';
    this.tenantService.uploadLogo(this.tenantId, file).subscribe({
      next: updated => {
        this.tenant = updated;
        this.previewUrl = resolveAssetUrl(updated.logoUrl);
        this.uploadingLogo = false;
        this.successMessage = 'Logo updated';
      },
      error: err => {
        this.uploadingLogo = false;
        this.errorMessage = err?.error?.message || 'Could not upload logo';
      }
    });
  }

  removeLogo(): void {
    if (!this.tenantId || !this.tenant?.hasLogo) {
      return;
    }
    this.uploadingLogo = true;
    this.errorMessage = '';
    this.tenantService.clearLogo(this.tenantId).subscribe({
      next: updated => {
        this.tenant = updated;
        this.previewUrl = null;
        this.uploadingLogo = false;
        this.successMessage = 'Logo removed';
      },
      error: err => {
        this.uploadingLogo = false;
        this.errorMessage = err?.error?.message || 'Could not remove logo';
      }
    });
  }
}
