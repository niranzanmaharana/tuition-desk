import { Component, OnInit, inject } from '@angular/core';
import { CommonModule, NgTemplateOutlet } from '@angular/common';
import { RouterLink } from '@angular/router';
import { resolveAssetUrl } from '../../../core/api-base';
import { Tenant } from '../../../models/auth.model';
import { TenantService } from '../../../services/tenant.service';
import { ToastService } from '../../../services/toast.service';
import { DataGridCellDirective } from '../../../shared/data-grid/data-grid-cell.directive';
import { DataGridContextMenuDirective } from '../../../shared/data-grid/data-grid-context-menu.directive';
import { DataGridComponent } from '../../../shared/data-grid/data-grid.component';
import { DataGridColumn } from '../../../shared/data-grid/data-grid.types';

@Component({
  selector: 'app-tenant-list',
  standalone: true,
  imports: [CommonModule, NgTemplateOutlet, RouterLink, DataGridComponent, DataGridCellDirective, DataGridContextMenuDirective],
  templateUrl: './tenant-list.component.html',
  styleUrl: './tenant-list.component.css'
})
export class TenantListComponent implements OnInit {
  private readonly tenantService = inject(TenantService);
  private readonly toast = inject(ToastService);

  tenants: Tenant[] = [];
  loading = false;
  visibleCount = 0;
  columnFiltered = false;

  readonly columns: DataGridColumn<Tenant>[] = [
    {
      key: 'name',
      header: 'Institute',
      filterPlaceholder: 'Filter institute…',
      value: (row) => row.name || '',
      cellClass: 'et-grid__td--rich et-grid__td--institute',
      minWidth: 200
    },
    {
      key: 'code',
      header: 'Code',
      filterPlaceholder: 'Filter code…',
      value: (row) => row.code || '',
      width: '8rem'
    },
    {
      key: 'contact',
      header: 'Contact',
      filterPlaceholder: 'Filter contact…',
      value: (row) => [row.contactNumber, row.email].filter(Boolean).join(' '),
      width: '14rem',
      minWidth: 180
    },
    {
      key: 'adminCount',
      header: 'Manage',
      sortKind: 'number',
      filterPlaceholder: 'Filter admins…',
      value: (row) =>
        row.adminCount
          ? `${row.adminCount} ${row.adminCount === 1 ? 'admin' : 'admins'}`
          : 'Add admin',
      sortValue: (row) => row.adminCount ?? 0,
      width: '14rem',
      minWidth: 180
    },
    {
      key: 'status',
      header: 'Status',
      filterType: 'select',
      filterOptions: [
        { label: 'Active', value: 'ACTIVE' },
        { label: 'Inactive', value: 'INACTIVE' }
      ],
      value: (row) => row.status || '',
      width: '7rem'
    },
    {
      key: 'actions',
      header: 'Actions',
      type: 'actions'
    }
  ];

  ngOnInit(): void {
    const navMessage = history.state?.['message'] as string | undefined;
    if (navMessage) {
      this.toast.success(navMessage);
      history.replaceState({}, '');
    }
    this.reload();
  }

  get activeCount(): number {
    return this.tenants.filter((t) => t.status === 'ACTIVE').length;
  }

  get inactiveCount(): number {
    return this.tenants.length - this.activeCount;
  }

  reload(): void {
    this.loading = true;
    this.visibleCount = 0;
    this.columnFiltered = false;
    this.tenantService.list().subscribe({
      next: (tenants) => {
        this.tenants = tenants;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.toast.error(err?.error?.message || 'Failed to load institutes');
      }
    });
  }

  onGridViewChange(view: { visible: number; loaded: number; filtered: boolean }): void {
    this.visibleCount = view.visible;
    this.columnFiltered = view.filtered;
  }

  toggleStatus(tenant: Tenant): void {
    if (!tenant.id) {
      return;
    }
    const next = tenant.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    this.tenantService.update(tenant.id, { status: next }).subscribe({
      next: () => this.reload(),
      error: (err) => {
        this.toast.error(err?.error?.message || 'Failed to update institute status');
      }
    });
  }

  logoUrl(tenant: Tenant): string | null {
    return resolveAssetUrl(tenant.logoUrl);
  }

  initials(name: string | undefined): string {
    if (!name?.trim()) {
      return 'IN';
    }
    const parts = name.trim().split(/\s+/).slice(0, 2);
    return parts.map((p) => p.charAt(0).toUpperCase()).join('');
  }
}
