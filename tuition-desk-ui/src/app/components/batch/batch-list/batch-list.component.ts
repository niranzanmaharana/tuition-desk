import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Batch } from '../../../models/batch.model';
import { Course } from '../../../models/course.model';
import { LIST_PAGE_SIZE } from '../../../models/page.model';
import { AuthService } from '../../../services/auth.service';
import { BatchService } from '../../../services/batch.service';
import { CourseService } from '../../../services/course.service';
import { ToastService } from '../../../services/toast.service';
import { formatEtDate } from '../../../shared/date/date-format';
import { DataGridCellDirective } from '../../../shared/data-grid/data-grid-cell.directive';
import { DataGridContextMenuDirective } from '../../../shared/data-grid/data-grid-context-menu.directive';
import { DataGridComponent } from '../../../shared/data-grid/data-grid.component';
import { DataGridColumn } from '../../../shared/data-grid/data-grid.types';
import { FloatingFilterPanelComponent } from '../../../shared/floating-filter-panel/floating-filter-panel.component';
import { PageSizeSelectComponent } from '../../../shared/page-size-select/page-size-select.component';
import { displaySchedule } from '../../../shared/schedule/schedule-format';
import { ScheduleViewComponent } from '../../../shared/schedule/schedule-view.component';

@Component({
  selector: 'app-batch-list',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    ReactiveFormsModule,
    FloatingFilterPanelComponent,
    PageSizeSelectComponent,
    ScheduleViewComponent,
    DataGridComponent,
    DataGridCellDirective, DataGridContextMenuDirective
  ],
  templateUrl: './batch-list.component.html',
  styleUrl: './batch-list.component.css'
})
export class BatchListComponent implements OnInit {
  batches: Batch[] = [];
  courses: Course[] = [];
  filterForm: FormGroup;
  loading = false;
  loadingMore = false;
  page = 0;
  pageSize = LIST_PAGE_SIZE;
  hasMore = false;
  totalElements = 0;
  visibleCount = 0;
  columnFiltered = false;
  readonly columns: DataGridColumn<Batch>[] = [
    {
      key: 'name',
      header: 'Batch',
      filterPlaceholder: 'Filter batch…',
      value: (row) => row.name || ''
    },
    {
      key: 'code',
      header: 'Code',
      filterPlaceholder: 'Filter code…',
      value: (row) => row.code || '',
      width: '8rem'
    },
    {
      key: 'courseName',
      header: 'Course',
      filterPlaceholder: 'Filter course…',
      value: (row) =>
        [row.courseName, row.courseCode ? `(${row.courseCode})` : ''].filter(Boolean).join(' ')
    },
    {
      key: 'schedule',
      header: 'Schedule',
      filterPlaceholder: 'Filter schedule…',
      value: (row) => displaySchedule(row.schedule) || row.schedule || '',
      width: '6rem'
    },
    {
      key: 'dates',
      header: 'Dates',
      sortKind: 'date',
      filterPlaceholder: 'Filter dates…',
      value: (row) => {
        const start = formatEtDate(row.startDate) || row.startDate || '';
        const end = formatEtDate(row.endDate) || row.endDate || '';
        if (!start && !end) {
          return '';
        }
        return `${start || '…'} → ${end || '…'}`;
      },
      sortValue: (row) => row.startDate || row.endDate || ''
    },
    {
      key: 'capacity',
      header: 'Capacity',
      sortKind: 'number',
      filterPlaceholder: 'Filter capacity…',
      value: (row) => row.capacity ?? '',
      sortValue: (row) => row.capacity ?? null,
      width: '6rem'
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
    private batchService: BatchService,
    private courseService: CourseService,
    private fb: FormBuilder,
    public auth: AuthService,
    private toast: ToastService
  ) {
    this.filterForm = this.fb.group({
      name: [''],
      code: [''],
      courseId: [''],
      includeInactive: [false]
    });
  }

  ngOnInit(): void {
    this.courseService.getActiveCourses().subscribe({
      next: (data) => (this.courses = data),
      error: (error) => console.error('Error loading courses:', error)
    });
    this.reload();
  }

  hasActiveListFilters(): boolean {
    const raw = this.filterForm.getRawValue();
    return !!(
      String(raw.name || '').trim() ||
      String(raw.code || '').trim() ||
      raw.courseId ||
      !!raw.includeInactive
    );
  }

  applyFilters(): void {
    this.reload();
  }

  clearFilters(): void {
    this.filterForm.reset({ name: '', code: '', courseId: '', includeInactive: false });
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
    this.batches = [];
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

  deactivateBatch(id: number): void {
    if (!confirm('Deactivate this batch?')) {
      return;
    }
    this.batchService.deactivateBatch(id).subscribe({
      next: () => this.reload(),
      error: (error) => {
        console.error('Error deactivating batch:', error);
        this.toast.error(error.error?.message || error.error || 'Error deactivating batch');
      }
    });
  }

  private loadPage(append: boolean): void {
    this.loading = !append;
    this.loadingMore = append;
    const raw = this.filterForm.getRawValue();
    const courseId = raw.courseId ? Number(raw.courseId) : null;
    this.batchService.searchBatches({
      page: this.page,
      size: this.pageSize,
      name: raw.name,
      code: raw.code,
      courseId,
      includeInactive: !!raw.includeInactive
    }).subscribe({
      next: (response) => {
        this.batches = append ? [...this.batches, ...response.content] : response.content;
        this.hasMore = response.hasNext;
        this.totalElements = response.totalElements;
        this.page = response.page + 1;
        this.loading = false;
        this.loadingMore = false;
      },
      error: (error) => {
        console.error('Error loading batches:', error);
        this.loading = false;
        this.loadingMore = false;
      }
    });
  }
}
