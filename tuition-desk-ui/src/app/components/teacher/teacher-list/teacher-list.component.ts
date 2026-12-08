import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { LIST_PAGE_SIZE } from '../../../models/page.model';
import { Teacher } from '../../../models/teacher.model';
import { AuthService } from '../../../services/auth.service';
import { TeacherService } from '../../../services/teacher.service';
import { ToastService } from '../../../services/toast.service';
import { formatEtDate } from '../../../shared/date/date-format';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { DataGridCellDirective } from '../../../shared/data-grid/data-grid-cell.directive';
import { DataGridContextMenuDirective } from '../../../shared/data-grid/data-grid-context-menu.directive';
import { DataGridComponent } from '../../../shared/data-grid/data-grid.component';
import { DataGridColumn } from '../../../shared/data-grid/data-grid.types';
import { FloatingFilterPanelComponent } from '../../../shared/floating-filter-panel/floating-filter-panel.component';
import { PageSizeSelectComponent } from '../../../shared/page-size-select/page-size-select.component';

@Component({
  selector: 'app-teacher-list',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    ReactiveFormsModule,
    DateInputComponent,
    FloatingFilterPanelComponent,
    PageSizeSelectComponent,
    DataGridComponent,
    DataGridCellDirective,
    DataGridContextMenuDirective
  ],
  templateUrl: './teacher-list.component.html',
  styleUrl: './teacher-list.component.css'
})
export class TeacherListComponent implements OnInit {
  teachers: Teacher[] = [];
  filterForm: FormGroup;
  loading = false;
  loadingMore = false;
  page = 0;
  pageSize = LIST_PAGE_SIZE;
  hasMore = false;
  totalElements = 0;
  visibleCount = 0;
  columnFiltered = false;

  readonly columns: DataGridColumn<Teacher>[] = [
    {
      key: 'fullName',
      header: 'Full Name',
      filterPlaceholder: 'Filter name…',
      value: (row) => row.fullName || '',
      minWidth: 180
    },
    {
      key: 'contactNumber',
      header: 'Contact',
      filterPlaceholder: 'Filter contact…',
      value: (row) => row.contactNumber || '',
      width: '9rem'
    },
    {
      key: 'joinDate',
      header: 'Join date',
      sortKind: 'date',
      filterPlaceholder: 'Filter date…',
      value: (row) => formatEtDate(row.joinDate) || row.joinDate || '',
      sortValue: (row) => row.joinDate || '',
      width: '9rem'
    },
    {
      key: 'monthlySalary',
      header: 'Monthly salary',
      sortKind: 'number',
      filterPlaceholder: 'Filter salary…',
      value: (row) => row.monthlySalary ?? '',
      sortValue: (row) => row.monthlySalary ?? null,
      width: '9rem'
    },
    {
      key: 'status',
      header: 'Status',
      filterType: 'select',
      filterOptions: [
        { label: 'ACTIVE', value: 'ACTIVE' },
        { label: 'INACTIVE', value: 'INACTIVE' }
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

  constructor(
    private teacherService: TeacherService,
    private fb: FormBuilder,
    public auth: AuthService,
    private toast: ToastService
  ) {
    this.filterForm = this.fb.group({
      name: [''],
      joinedFrom: [''],
      joinedTo: [''],
      includeInactive: [false]
    });
  }

  ngOnInit(): void {
    this.reload();
  }

  hasActiveListFilters(): boolean {
    const raw = this.filterForm.getRawValue();
    return !!(
      String(raw.name || '').trim() ||
      raw.joinedFrom ||
      raw.joinedTo ||
      !!raw.includeInactive
    );
  }

  applyFilters(): void {
    this.reload();
  }

  clearFilters(): void {
    this.filterForm.reset({
      name: '',
      joinedFrom: '',
      joinedTo: '',
      includeInactive: false
    });
    this.reload();
  }

  onPageSizeChange(size: number): void {
    if (size === this.pageSize) {
      return;
    }
    this.pageSize = size;
    this.reload();
  }

  reload(): void {
    this.page = 0;
    this.teachers = [];
    this.hasMore = false;
    this.visibleCount = 0;
    this.columnFiltered = false;
    this.loadPage(false);
  }

  loadMore(): void {
    if (this.loading || this.loadingMore || !this.hasMore) {
      return;
    }
    this.loadPage(true);
  }

  onGridViewChange(view: { visible: number; loaded: number; filtered: boolean }): void {
    this.visibleCount = view.visible;
    this.columnFiltered = view.filtered;
  }

  deleteTeacher(id: number): void {
    if (!confirm('Are you sure you want to deactivate this teacher?')) {
      return;
    }
    this.teacherService.deleteTeacher(id).subscribe({
      next: () => this.reload(),
      error: (error) => {
        console.error('Error deactivating teacher:', error);
        this.toast.error(error.error?.message || 'Could not deactivate teacher');
      }
    });
  }

  private loadPage(append: boolean): void {
    if (append) {
      this.loadingMore = true;
    } else {
      this.loading = true;
    }

    const raw = this.filterForm.getRawValue();
    this.teacherService.searchTeachers({
      page: this.page,
      size: this.pageSize,
      name: raw.name,
      joinedFrom: raw.joinedFrom || null,
      joinedTo: raw.joinedTo || null,
      includeInactive: !!raw.includeInactive
    }).subscribe({
      next: (response) => {
        this.teachers = append ? [...this.teachers, ...response.content] : response.content;
        this.hasMore = response.hasNext;
        this.totalElements = response.totalElements;
        this.page = response.page + 1;
        this.loading = false;
        this.loadingMore = false;
      },
      error: (error) => {
        console.error('Error loading teachers:', error);
        this.loading = false;
        this.loadingMore = false;
      }
    });
  }
}
