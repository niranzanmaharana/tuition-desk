import { CommonModule, NgTemplateOutlet } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Designation } from '../../../models/designation.model';
import { AuthService } from '../../../services/auth.service';
import { DesignationService } from '../../../services/designation.service';
import { ToastService } from '../../../services/toast.service';
import { DataGridCellDirective } from '../../../shared/data-grid/data-grid-cell.directive';
import { DataGridContextMenuDirective } from '../../../shared/data-grid/data-grid-context-menu.directive';
import { DataGridComponent } from '../../../shared/data-grid/data-grid.component';
import { DataGridColumn } from '../../../shared/data-grid/data-grid.types';

@Component({
  selector: 'app-designation-list',
  standalone: true,
  imports: [
    CommonModule,
    NgTemplateOutlet,
    RouterLink,
    DataGridComponent,
    DataGridCellDirective,
    DataGridContextMenuDirective
  ],
  templateUrl: './designation-list.component.html',
  styleUrl: './designation-list.component.css'
})
export class DesignationListComponent implements OnInit {
  private readonly designations = inject(DesignationService);
  private readonly toast = inject(ToastService);
  readonly auth = inject(AuthService);

  rows: Designation[] = [];
  loading = false;
  visibleCount = 0;
  columnFiltered = false;

  readonly columns: DataGridColumn<Designation>[] = [
    {
      key: 'name',
      header: 'Name',
      filterPlaceholder: 'Filter name…',
      value: (row) => row.name || '',
      minWidth: 160
    },
    {
      key: 'description',
      header: 'Description',
      filterPlaceholder: 'Filter description…',
      value: (row) => row.description || '',
      minWidth: 180
    },
    {
      key: 'staffCount',
      header: 'Staff',
      sortKind: 'number',
      filterPlaceholder: 'Filter count…',
      value: (row) => row.staffCount ?? 0,
      sortValue: (row) => row.staffCount ?? 0,
      width: '7rem'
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

  load(): void {
    this.loading = true;
    this.visibleCount = 0;
    this.columnFiltered = false;
    this.designations.list(false).subscribe({
      next: (list) => {
        this.rows = list;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.toast.error(err?.error?.message || 'Could not load designations');
      }
    });
  }

  onGridViewChange(view: { visible: number; loaded: number; filtered: boolean }): void {
    this.visibleCount = view.visible;
    this.columnFiltered = view.filtered;
  }

  canWrite(): boolean {
    return this.auth.canWriteFeature(this.auth.features.FEATURE_STAFF_PERMISSIONS);
  }

  deactivate(row: Designation): void {
    if (!row.id || row.status === 'INACTIVE' || !this.canWrite()) {
      return;
    }
    this.designations.deactivate(row.id).subscribe({
      next: () => {
        this.toast.success(`${row.name} deactivated`);
        this.load();
      },
      error: (err) => {
        this.toast.error(err?.error?.message || 'Could not deactivate designation');
      }
    });
  }
}
