import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { LIST_PAGE_SIZE } from '../../../models/page.model';
import { Student } from '../../../models/student.model';
import { AuthService } from '../../../services/auth.service';
import { StudentService } from '../../../services/student.service';
import { ToastService } from '../../../services/toast.service';
import { formatEtDate } from '../../../shared/date/date-format';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { DataGridCellDirective } from '../../../shared/data-grid/data-grid-cell.directive';
import { DataGridContextMenuDirective } from '../../../shared/data-grid/data-grid-context-menu.directive';
import { DataGridComponent } from '../../../shared/data-grid/data-grid.component';
import { DataGridColumn } from '../../../shared/data-grid/data-grid.types';
import { FloatingFilterPanelComponent } from '../../../shared/floating-filter-panel/floating-filter-panel.component';
import { PageSizeSelectComponent } from '../../../shared/page-size-select/page-size-select.component';
import { StudentAvatarComponent } from '../../../shared/student-avatar/student-avatar.component';

@Component({
  selector: 'app-student-list',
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
    DataGridContextMenuDirective,
    StudentAvatarComponent
  ],
  templateUrl: './student-list.component.html',
  styleUrl: './student-list.component.css'
})
export class StudentListComponent implements OnInit {
  students: Student[] = [];
  filterForm: FormGroup;
  loading = false;
  loadingMore = false;
  page = 0;
  pageSize = LIST_PAGE_SIZE;
  hasMore = false;
  totalElements = 0;
  visibleCount = 0;
  columnFiltered = false;
  selectedIds = new Set<number>();

  readonly columns: DataGridColumn<Student>[] = [
    {
      key: 'select',
      header: '',
      type: 'actions',
      width: '3rem',
      minWidth: 44,
      hideable: false,
      resizable: false
    },
    {
      key: 'registrationNumber',
      header: 'Regd No.',
      filterPlaceholder: 'Filter regd no…',
      value: (row) => row.registrationNumber || '',
      width: '9.5rem'
    },
    {
      key: 'rollNumber',
      header: 'Roll No.',
      sortKind: 'number',
      filterPlaceholder: 'Filter roll no…',
      value: (row) => row.rollNumber ?? '',
      sortValue: (row) => row.rollNumber ?? null,
      width: '7rem'
    },
    {
      key: 'fullName',
      header: 'Full Name',
      filterPlaceholder: 'Filter name…',
      value: (row) => row.fullName || '',
      cellClass: 'et-grid__td--rich',
      minWidth: 180
    },
    {
      key: 'enrolledDate',
      header: 'Date of joining',
      sortKind: 'date',
      filterPlaceholder: 'Filter date…',
      value: (row) => formatEtDate(row.enrolledDate) || row.enrolledDate || '',
      sortValue: (row) => row.enrolledDate || '',
      width: '9rem'
    },
    {
      key: 'courseName',
      header: 'Course',
      filterPlaceholder: 'Filter course…',
      value: (row) =>
        [row.courseName, row.courseCode ? `(${row.courseCode})` : ''].filter(Boolean).join(' ')
    },
    {
      key: 'classGrade',
      header: 'Class/Grade',
      filterPlaceholder: 'Filter class…',
      value: (row) => row.classGrade || ''
    },
    {
      key: 'enrollment',
      header: 'Enrollment',
      filterType: 'select',
      filterOptions: [
        { label: 'Enrolled', value: 'Enrolled' },
        { label: 'Registered', value: 'Registered' }
      ],
      value: (row) => (row.enrolled ? 'Enrolled' : 'Registered'),
      width: '8rem'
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
    private studentService: StudentService,
    private fb: FormBuilder,
    private router: Router,
    public auth: AuthService,
    private toast: ToastService
  ) {
    this.filterForm = this.fb.group({
      name: [''],
      rollNumber: [''],
      joinedFrom: [''],
      joinedTo: [''],
      enrollmentStatus: ['ALL'],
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
      String(raw.rollNumber || '').trim() ||
      raw.joinedFrom ||
      raw.joinedTo ||
      (raw.enrollmentStatus && raw.enrollmentStatus !== 'ALL') ||
      !!raw.includeInactive
    );
  }

  applyFilters(): void {
    this.reload();
  }

  clearFilters(): void {
    this.filterForm.reset({
      name: '',
      rollNumber: '',
      joinedFrom: '',
      joinedTo: '',
      enrollmentStatus: 'ALL',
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
    this.students = [];
    this.hasMore = false;
    this.visibleCount = 0;
    this.columnFiltered = false;
    this.selectedIds.clear();
    this.loadPage(false);
  }

  canSelect(row: Student): boolean {
    return !row.enrolled && row.status === 'ACTIVE' && row.id != null;
  }

  isSelected(id: number | undefined): boolean {
    return id != null && this.selectedIds.has(id);
  }

  selectableLoaded(): Student[] {
    return this.students.filter((s) => this.canSelect(s));
  }

  selectedCount(): number {
    return this.selectedIds.size;
  }

  allSelectableSelected(): boolean {
    const selectable = this.selectableLoaded();
    return selectable.length > 0 && selectable.every((s) => this.selectedIds.has(s.id!));
  }

  toggleRow(row: Student, checked: boolean): void {
    if (!this.canSelect(row) || row.id == null) {
      return;
    }
    if (checked) {
      this.selectedIds.add(row.id);
    } else {
      this.selectedIds.delete(row.id);
    }
  }

  toggleSelectAllLoaded(checked: boolean): void {
    for (const student of this.selectableLoaded()) {
      if (checked) {
        this.selectedIds.add(student.id!);
      } else {
        this.selectedIds.delete(student.id!);
      }
    }
  }

  enrollSelected(): void {
    const ids = [...this.selectedIds];
    if (!ids.length) {
      return;
    }
    this.router.navigate(['/enrollments/bulk'], { state: { studentIds: ids } });
    this.selectedIds.clear();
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

  deleteStudent(id: number): void {
    if (!confirm('Are you sure you want to deactivate this student?')) {
      return;
    }
    this.studentService.deleteStudent(id).subscribe({
      next: () => this.reload(),
      error: (error) => {
        console.error('Error deleting student:', error);
        this.toast.error(error?.error?.message || 'Error deleting student');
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
    const rollRaw = String(raw.rollNumber ?? '').trim();
    const rollNumber = rollRaw ? Number(rollRaw) : null;

    this.studentService.searchStudents({
      page: this.page,
      size: this.pageSize,
      name: raw.name,
      rollNumber: rollNumber != null && !Number.isNaN(rollNumber) ? rollNumber : null,
      joinedFrom: raw.joinedFrom || null,
      joinedTo: raw.joinedTo || null,
      enrollmentStatus: raw.enrollmentStatus,
      includeInactive: !!raw.includeInactive
    }).subscribe({
      next: (response) => {
        this.students = append ? [...this.students, ...response.content] : response.content;
        this.hasMore = response.hasNext;
        this.totalElements = response.totalElements;
        this.page = response.page + 1;
        const loadedIds = new Set(this.students.map((s) => s.id).filter((id): id is number => id != null));
        this.selectedIds = new Set([...this.selectedIds].filter((id) => loadedIds.has(id)));
        this.loading = false;
        this.loadingMore = false;
      },
      error: (error) => {
        console.error('Error loading students:', error);
        this.loading = false;
        this.loadingMore = false;
      }
    });
  }
}
