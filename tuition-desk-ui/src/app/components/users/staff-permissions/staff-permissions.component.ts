import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Designation } from '../../../models/designation.model';
import { FeatureAccess, StaffFeatureGrant, UserAccount } from '../../../models/auth.model';
import { AuthService } from '../../../services/auth.service';
import { DesignationService } from '../../../services/designation.service';
import { ToastService } from '../../../services/toast.service';
import { UserAccountService } from '../../../services/user-account.service';

@Component({
  selector: 'app-staff-permissions',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './staff-permissions.component.html',
  styleUrl: './staff-permissions.component.css'
})
export class StaffPermissionsComponent implements OnInit {
  private readonly users = inject(UserAccountService);
  private readonly designationApi = inject(DesignationService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  readonly auth = inject(AuthService);

  userId: number | null = null;
  user: UserAccount | null = null;
  designations: Designation[] = [];
  selectedDesignationId: number | null = null;
  inheritedGrants: StaffFeatureGrant[] = [];
  loading = true;
  saving = false;

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (!idParam) {
      this.loading = false;
      this.toast.error('Staff user not found');
      return;
    }
    this.userId = Number(idParam);
    this.load();
  }

  load(): void {
    if (!this.userId) {
      return;
    }
    this.loading = true;
    this.designationApi.list(true).subscribe({
      next: (designations) => {
        this.designations = designations;
        this.users.list().subscribe({
          next: (list) => {
            const found = list.find((u) => u.id === this.userId);
            if (!found || found.role !== 'STAFF') {
              this.loading = false;
              this.toast.error('Staff user not found');
              this.router.navigate(['/users']);
              return;
            }
            this.user = found;
            this.selectedDesignationId = found.designationId ?? null;
            this.users.getPermissions(this.userId!).subscribe({
              next: (grants) => {
                this.inheritedGrants = grants;
                this.loading = false;
              },
              error: (err) => {
                this.loading = false;
                this.toast.error(err?.error?.message || 'Could not load permissions');
              }
            });
          },
          error: (err) => {
            this.loading = false;
            this.toast.error(err?.error?.message || 'Could not load staff user');
          }
        });
      },
      error: (err) => {
        this.loading = false;
        this.toast.error(err?.error?.message || 'Could not load designations');
      }
    });
  }

  save(): void {
    if (!this.userId || this.selectedDesignationId == null) {
      this.toast.error('Select a designation');
      return;
    }
    if (!this.auth.canWriteFeature(this.auth.features.FEATURE_STAFF_PERMISSIONS)) {
      this.toast.error('You do not have permission to change staff designation');
      return;
    }
    this.saving = true;
    this.users.changeDesignation(this.userId, this.selectedDesignationId).subscribe({
      next: () => {
        this.saving = false;
        this.toast.success(`Designation updated for ${this.user?.username}`);
        this.router.navigate(['/users']);
      },
      error: (err) => {
        this.saving = false;
        this.toast.error(err?.error?.message || 'Could not change designation');
      }
    });
  }

  accessLabel(access: FeatureAccess | string): string {
    return access === 'WRITE' ? 'WRITE' : 'READ';
  }
}
