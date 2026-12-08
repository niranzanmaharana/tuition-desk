import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Tenant } from '../../../models/auth.model';
import { EntitlementModule, TenantEntitlements } from '../../../models/entitlement.model';
import { EntitlementApiService } from '../../../services/entitlement.service';
import { TenantService } from '../../../services/tenant.service';
import { ToastService } from '../../../services/toast.service';

@Component({
  selector: 'app-tenant-modules',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './tenant-modules.component.html',
  styleUrl: './tenant-modules.component.css'
})
export class TenantModulesComponent implements OnInit {
  private readonly tenantService = inject(TenantService);
  private readonly entitlementApi = inject(EntitlementApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly toast = inject(ToastService);

  tenantId: number | null = null;
  tenant: Tenant | null = null;
  loading = true;
  saving = false;
  entitlementModules: EntitlementModule[] = [];

  get alwaysOnModules(): EntitlementModule[] {
    return this.entitlementModules.filter((m) => !!m.alwaysOn);
  }

  get coreModules(): EntitlementModule[] {
    return this.entitlementModules.filter(
      (m) => !m.alwaysOn && (m.kind || '').toUpperCase() === 'CORE'
    );
  }

  get addonModules(): EntitlementModule[] {
    return this.entitlementModules.filter(
      (m) => !m.alwaysOn && (m.kind || '').toUpperCase() !== 'CORE'
    );
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (!idParam) {
      this.loading = false;
      this.toast.error('Institute not found');
      return;
    }
    this.tenantId = Number(idParam);
    this.load();
  }

  load(): void {
    if (!this.tenantId) {
      return;
    }
    this.loading = true;
    this.tenantService.get(this.tenantId).subscribe({
      next: (tenant) => {
        this.tenant = tenant;
        this.entitlementApi.getTenantEntitlements(this.tenantId!).subscribe({
          next: (view) => {
            this.entitlementModules = view.modules || [];
            this.loading = false;
          },
          error: (err) => {
            this.loading = false;
            this.toast.error(err?.error?.message || 'Could not load module access');
          }
        });
      },
      error: (err) => {
        this.loading = false;
        this.toast.error(err?.error?.message || 'Could not load institute');
      }
    });
  }

  onModuleToggle(module: EntitlementModule, event: Event): void {
    if (module.alwaysOn) {
      (event.target as HTMLInputElement).checked = true;
      module.enabled = true;
      return;
    }
    module.enabled = (event.target as HTMLInputElement).checked;
  }

  save(): void {
    if (!this.tenantId) {
      return;
    }
    this.saving = true;
    const payload: TenantEntitlements = {
      tenantId: this.tenantId,
      modules: this.entitlementModules.map((m) => ({
        code: m.code,
        name: m.name,
        kind: m.kind,
        alwaysOn: m.alwaysOn,
        defaultEnabled: m.defaultEnabled,
        platformConfigurable: m.platformConfigurable,
        enabled: !!m.enabled,
        seatLimit: m.seatLimit ?? null,
        features: []
      }))
    };
    this.entitlementApi.updateTenantEntitlements(this.tenantId, payload).subscribe({
      next: (view) => {
        this.entitlementModules = view.modules || [];
        this.saving = false;
        this.toast.success('Module access saved');
      },
      error: (err) => {
        this.saving = false;
        this.toast.error(err?.error?.message || 'Could not save module access');
      }
    });
  }
}
