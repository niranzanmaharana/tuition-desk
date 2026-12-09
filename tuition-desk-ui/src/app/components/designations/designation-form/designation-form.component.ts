import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FeatureAccess, StaffFeatureGrant } from '../../../models/auth.model';
import { EntitlementFeature } from '../../../models/entitlement.model';
import { AuthService } from '../../../services/auth.service';
import { DesignationService } from '../../../services/designation.service';
import { ToastService } from '../../../services/toast.service';
import { UserAccountService } from '../../../services/user-account.service';

type AccessChoice = '' | FeatureAccess;

@Component({
  selector: 'app-designation-form',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, RouterLink],
  templateUrl: './designation-form.component.html',
  styleUrl: './designation-form.component.css'
})
export class DesignationFormComponent implements OnInit {
  private readonly designations = inject(DesignationService);
  private readonly users = inject(UserAccountService);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  readonly auth = inject(AuthService);

  isEdit = false;
  designationId: number | null = null;
  staffCount = 0;
  submitted = false;
  saving = false;
  loading = false;

  assignableFeatures: EntitlementFeature[] = [];
  permissionDraft: Record<string, AccessChoice> = {};

  form = this.fb.group({
    name: ['', Validators.required],
    description: [''],
    status: ['ACTIVE']
  });

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    this.loadAssignableFeatures();
    if (idParam) {
      this.isEdit = true;
      this.designationId = Number(idParam);
      this.loadDesignation(this.designationId);
    }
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

  loadDesignation(id: number): void {
    this.loading = true;
    this.designations.get(id).subscribe({
      next: (row) => {
        this.form.patchValue({
          name: row.name,
          description: row.description || '',
          status: row.status || 'ACTIVE'
        });
        this.staffCount = row.staffCount ?? 0;
        this.permissionDraft = this.toDraft(row.permissions || []);
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.toast.error(err?.error?.message || 'Could not load designation');
        this.router.navigate(['/designations']);
      }
    });
  }

  setAccess(code: string, value: string): void {
    this.permissionDraft[code] = (value as AccessChoice) || '';
  }

  accessFor(code: string): AccessChoice {
    return this.permissionDraft[code] || '';
  }

  onSubmit(): void {
    this.submitted = true;
    if (this.form.invalid) {
      return;
    }
    if (!this.auth.canWriteFeature(this.auth.features.FEATURE_STAFF_PERMISSIONS)) {
      this.toast.error('You do not have permission to manage designations');
      return;
    }

    if (
      this.isEdit &&
      this.staffCount > 0 &&
      !confirm(
        `This designation is assigned to ${this.staffCount} staff. Saving will update their permissions. Continue?`
      )
    ) {
      return;
    }

    this.saving = true;
    const value = this.form.getRawValue();
    const payload = {
      name: (value.name || '').trim(),
      description: (value.description || '').trim() || undefined,
      status: value.status || 'ACTIVE',
      permissions: this.collectGrants(this.permissionDraft)
    };

    const request$ =
      this.isEdit && this.designationId != null
        ? this.designations.update(this.designationId, payload)
        : this.designations.create(payload);

    request$.subscribe({
      next: () => {
        this.saving = false;
        this.toast.success(this.isEdit ? 'Designation updated' : 'Designation created');
        this.router.navigate(['/designations']);
      },
      error: (err) => {
        this.saving = false;
        this.toast.error(err?.error?.message || 'Could not save designation');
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
