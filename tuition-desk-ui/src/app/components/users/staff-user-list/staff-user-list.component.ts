import { CommonModule, NgTemplateOutlet } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { UserAccount } from '../../../models/auth.model';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { UserAccountService } from '../../../services/user-account.service';
import { DataGridCellDirective } from '../../../shared/data-grid/data-grid-cell.directive';
import { DataGridContextMenuDirective } from '../../../shared/data-grid/data-grid-context-menu.directive';
import { DataGridComponent } from '../../../shared/data-grid/data-grid.component';
import { DataGridColumn } from '../../../shared/data-grid/data-grid.types';

@Component({
  selector: 'app-staff-user-list',
  standalone: true,
  imports: [
    CommonModule,
    NgTemplateOutlet,
    RouterLink,
    DataGridComponent,
    DataGridCellDirective,
    DataGridContextMenuDirective
  ],
  templateUrl: './staff-user-list.component.html',
  styleUrl: './staff-user-list.component.css'
})
export class StaffUserListComponent implements OnInit {
  private readonly users = inject(UserAccountService);
  private readonly toast = inject(ToastService);
  readonly auth = inject(AuthService);

  staff: UserAccount[] = [];
  loading = false;
  visibleCount = 0;
  columnFiltered = false;

  readonly columns: DataGridColumn<UserAccount>[] = [
    {
      key: 'staffCode',
      header: 'Staff code',
      filterPlaceholder: 'Filter staff code…',
      value: (row) => row.staffCode || '',
      width: '9.5rem'
    },
    {
      key: 'username',
      header: 'Username',
      filterPlaceholder: 'Filter username…',
      value: (row) => row.username || '',
      minWidth: 140
    },
    {
      key: 'fullName',
      header: 'Full name',
      filterPlaceholder: 'Filter name…',
      value: (row) => row.fullName || '',
      minWidth: 160
    },
    {
      key: 'designation',
      header: 'Designation',
      filterPlaceholder: 'Filter designation…',
      value: (row) => row.designationName || '',
      minWidth: 140
    },
    {
      key: 'contactNumber',
      header: 'Mobile',
      filterPlaceholder: 'Filter mobile…',
      value: (row) => row.contactNumber || '',
      width: '9rem'
    },
    {
      key: 'monthlySalary',
      header: 'Salary',
      sortKind: 'number',
      filterPlaceholder: 'Filter salary…',
      value: (row) => row.monthlySalary ?? '',
      sortValue: (row) => row.monthlySalary ?? null,
      width: '8rem'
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
    this.load();
  }

  get activeCount(): number {
    return this.staff.filter((u) => u.status === 'ACTIVE').length;
  }

  get inactiveCount(): number {
    return this.staff.length - this.activeCount;
  }

  load(): void {
    this.loading = true;
    this.visibleCount = 0;
    this.columnFiltered = false;
    this.users.list().subscribe({
      next: (list) => {
        this.staff = list.filter((u) => u.role === 'STAFF');
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.toast.error(err?.error?.message || 'Could not load staff users');
      }
    });
  }

  onGridViewChange(view: { visible: number; loaded: number; filtered: boolean }): void {
    this.visibleCount = view.visible;
    this.columnFiltered = view.filtered;
  }

  isSelf(user: UserAccount): boolean {
    return !!user.id && user.id === this.auth.getSession()?.userId;
  }

  canEdit(user: UserAccount): boolean {
    return (
      user.role === 'STAFF' &&
      !!user.id &&
      this.auth.canWriteFeature(this.auth.features.FEATURE_STAFF_USERS)
    );
  }

  canManageAccess(user: UserAccount): boolean {
    return (
      user.role === 'STAFF' &&
      user.status === 'ACTIVE' &&
      !!user.id &&
      this.auth.canWriteFeature(this.auth.features.FEATURE_STAFF_PERMISSIONS)
    );
  }

  canDeactivate(user: UserAccount): boolean {
    return (
      user.role === 'STAFF' &&
      user.status === 'ACTIVE' &&
      !this.isSelf(user) &&
      this.auth.canWriteFeature(this.auth.features.FEATURE_STAFF_USERS)
    );
  }

  deactivate(user: UserAccount): void {
    if (!user.id || !this.canDeactivate(user)) {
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
}
