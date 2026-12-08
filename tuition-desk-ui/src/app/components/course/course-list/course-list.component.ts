import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Course } from '../../../models/course.model';
import { LIST_PAGE_SIZE } from '../../../models/page.model';
import { AuthService } from '../../../services/auth.service';
import { CourseService } from '../../../services/course.service';
import { ToastService } from '../../../services/toast.service';
import { DataGridCellDirective } from '../../../shared/data-grid/data-grid-cell.directive';
import { DataGridContextMenuDirective } from '../../../shared/data-grid/data-grid-context-menu.directive';
import { DataGridComponent } from '../../../shared/data-grid/data-grid.component';
import { DataGridColumn } from '../../../shared/data-grid/data-grid.types';
import { FloatingFilterPanelComponent } from '../../../shared/floating-filter-panel/floating-filter-panel.component';
import { PageSizeSelectComponent } from '../../../shared/page-size-select/page-size-select.component';

@Component({
  selector: 'app-course-list',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    ReactiveFormsModule,
    FloatingFilterPanelComponent,
    PageSizeSelectComponent,
    DataGridComponent,
    DataGridCellDirective, DataGridContextMenuDirective
  ],
  templateUrl: './course-list.component.html',
  styleUrl: './course-list.component.css'
})
export class CourseListComponent implements OnInit {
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
  readonly columns: DataGridColumn<Course>[] = [
    {
      key: 'name',
      header: 'Name',
      filterPlaceholder: 'Filter name…',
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
      key: 'gradeSubjects',
      header: 'Grade / Subjects',
      filterPlaceholder: 'Filter grade or subject…',
      value: (row) =>
        [row.classGrade || '', this.formatSubjects(row)].filter(Boolean).join(' · ')
    },
    {
      key: 'feeAmount',
      header: 'Fee',
      sortKind: 'number',
      filterPlaceholder: 'Filter fee…',
      value: (row) => Number(row.feeAmount ?? 0),
      width: '9rem'
    },
    {
      key: 'batchCount',
      header: 'Batches',
      sortKind: 'number',
      filterPlaceholder: 'Filter batches…',
      value: (row) => row.batchCount || 0,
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
    private courseService: CourseService,
    private fb: FormBuilder,
    public auth: AuthService,
    private toast: ToastService
  ) {
    this.filterForm = this.fb.group({
      name: [''],
      code: [''],
      includeInactive: [false]
    });
  }

  ngOnInit(): void {
    this.reload();
  }

  hasActiveListFilters(): boolean {
    const raw = this.filterForm.getRawValue();
    return !!(String(raw.name || '').trim() || String(raw.code || '').trim() || !!raw.includeInactive);
  }

  applyFilters(): void {
    this.reload();
  }

  clearFilters(): void {
    this.filterForm.reset({ name: '', code: '', includeInactive: false });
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
    this.courses = [];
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

  formatSubjects(course: Course): string {
    return (course.subjects || []).map((subject) => subject.name).join(', ');
  }

  feeLabel(course: Course): string {
    const amount = Number(course.feeAmount ?? 0).toLocaleString('en-IN', {
      style: 'currency',
      currency: 'INR',
      minimumFractionDigits: 0,
      maximumFractionDigits: 2
    });
    return `${amount} / ${course.feeType === 'YEARLY' ? 'year' : 'month'}`;
  }

  deactivateCourse(id: number): void {
    if (!confirm('Deactivate this course? Existing batches stay linked but the course will be inactive.')) {
      return;
    }
    this.courseService.deactivateCourse(id).subscribe({
      next: () => this.reload(),
      error: (error) => {
        console.error('Error deactivating course:', error);
        this.toast.error(error.error?.message || error.error || 'Error deactivating course');
      }
    });
  }

  private loadPage(append: boolean): void {
    this.loading = !append;
    this.loadingMore = append;
    const raw = this.filterForm.getRawValue();
    this.courseService.searchCourses({
      page: this.page,
      size: this.pageSize,
      name: raw.name,
      code: raw.code,
      includeInactive: !!raw.includeInactive
    }).subscribe({
      next: (response) => {
        this.courses = append ? [...this.courses, ...response.content] : response.content;
        this.hasMore = response.hasNext;
        this.totalElements = response.totalElements;
        this.page = response.page + 1;
        this.loading = false;
        this.loadingMore = false;
      },
      error: (error) => {
        console.error('Error loading courses:', error);
        this.loading = false;
        this.loadingMore = false;
      }
    });
  }
}
