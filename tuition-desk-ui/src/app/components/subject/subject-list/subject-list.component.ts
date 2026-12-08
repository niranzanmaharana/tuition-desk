import { Component, HostListener, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { LIST_PAGE_SIZE } from '../../../models/page.model';
import { Subject } from '../../../models/subject.model';
import { AuthService } from '../../../services/auth.service';
import { SubjectService } from '../../../services/subject.service';
import { DataGridCellDirective } from '../../../shared/data-grid/data-grid-cell.directive';
import { DataGridContextMenuDirective } from '../../../shared/data-grid/data-grid-context-menu.directive';
import { DataGridComponent } from '../../../shared/data-grid/data-grid.component';
import { DataGridColumn } from '../../../shared/data-grid/data-grid.types';
import { PageSizeSelectComponent } from '../../../shared/page-size-select/page-size-select.component';

@Component({
  selector: 'app-subject-list',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    PageSizeSelectComponent,
    DataGridComponent,
    DataGridCellDirective, DataGridContextMenuDirective
  ],
  templateUrl: './subject-list.component.html',
  styleUrl: './subject-list.component.css'
})
export class SubjectListComponent implements OnInit {
  subjects: Subject[] = [];
  loading = false;
  loadingMore = false;
  saving = false;
  addModalOpen = false;
  errorMessage = '';
  listError = '';
  page = 0;
  pageSize = LIST_PAGE_SIZE;
  hasMore = false;
  totalElements = 0;
  visibleCount = 0;
  columnFiltered = false;
  filtersVisible = false;
  subjectForm: FormGroup;
  filterForm: FormGroup;

  readonly columns: DataGridColumn<Subject>[] = [
    {
      key: 'name',
      header: 'Name',
      filterPlaceholder: 'Filter name…',
      value: (row) => row.name || ''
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
      width: '8rem'
    },
    {
      key: 'actions',
      header: 'Actions',
      type: 'actions'
    }
  ];

  constructor(
    private subjectService: SubjectService,
    private fb: FormBuilder,
    public auth: AuthService
  ) {
    this.subjectForm = this.fb.group({
      name: ['', Validators.required]
    });
    this.filterForm = this.fb.group({
      name: [''],
      includeInactive: [false]
    });
  }

  ngOnInit(): void {
    this.reload();
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.addModalOpen && !this.saving) {
      this.closeAddModal();
    }
  }

  openAddModal(): void {
    this.errorMessage = '';
    this.subjectForm.reset({ name: '' });
    this.addModalOpen = true;
  }

  closeAddModal(): void {
    if (this.saving) {
      return;
    }
    this.addModalOpen = false;
    this.errorMessage = '';
    this.subjectForm.reset({ name: '' });
  }

  toggleFilters(): void {
    this.filtersVisible = !this.filtersVisible;
  }

  hasActiveListFilters(): boolean {
    const raw = this.filterForm.getRawValue();
    return !!(String(raw.name || '').trim() || !!raw.includeInactive);
  }

  applyFilters(): void {
    this.reload();
  }

  clearFilters(): void {
    this.filterForm.reset({ name: '', includeInactive: false });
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
    this.subjects = [];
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

  addSubject(): void {
    this.errorMessage = '';
    if (this.subjectForm.invalid) {
      this.subjectForm.markAllAsTouched();
      return;
    }
    this.saving = true;
    this.subjectService.findOrCreate(String(this.subjectForm.value.name || '').trim()).subscribe({
      next: () => {
        this.saving = false;
        this.closeAddModal();
        this.reload();
      },
      error: (error) => {
        this.errorMessage = error.error?.message || error.error || 'Error saving subject';
        this.saving = false;
      }
    });
  }

  deactivateSubject(id: number): void {
    if (!confirm('Deactivate this subject? Courses that already use it keep the link.')) {
      return;
    }
    this.listError = '';
    this.subjectService.deactivateSubject(id).subscribe({
      next: () => this.reload(),
      error: (error) => {
        this.listError = error.error?.message || error.error || 'Error deactivating subject';
      }
    });
  }

  private loadPage(append: boolean): void {
    this.loading = !append;
    this.loadingMore = append;
    const raw = this.filterForm.getRawValue();
    this.subjectService.searchSubjectsPaged({
      page: this.page,
      size: this.pageSize,
      name: raw.name,
      includeInactive: !!raw.includeInactive
    }).subscribe({
      next: (response) => {
        this.subjects = append ? [...this.subjects, ...response.content] : response.content;
        this.hasMore = response.hasNext;
        this.totalElements = response.totalElements;
        this.page = response.page + 1;
        this.loading = false;
        this.loadingMore = false;
      },
      error: (error) => {
        console.error('Error loading subjects:', error);
        this.loading = false;
        this.loadingMore = false;
      }
    });
  }
}
