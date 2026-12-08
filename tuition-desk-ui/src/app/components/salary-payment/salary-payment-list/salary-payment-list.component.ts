import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { LIST_PAGE_SIZE } from '../../../models/page.model';
import { SalaryPayment } from '../../../models/salary-payment.model';
import { AuthService } from '../../../services/auth.service';
import { SalaryPaymentService } from '../../../services/salary-payment.service';
import { ToastService } from '../../../services/toast.service';
import { formatEtDate } from '../../../shared/date/date-format';
import { DataGridCellDirective } from '../../../shared/data-grid/data-grid-cell.directive';
import { DataGridContextMenuDirective } from '../../../shared/data-grid/data-grid-context-menu.directive';
import { DataGridComponent } from '../../../shared/data-grid/data-grid.component';
import { DataGridColumn } from '../../../shared/data-grid/data-grid.types';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { FloatingFilterPanelComponent } from '../../../shared/floating-filter-panel/floating-filter-panel.component';
import { MonthInputComponent } from '../../../shared/month-input/month-input.component';
import { PageSizeSelectComponent } from '../../../shared/page-size-select/page-size-select.component';

@Component({
  selector: 'app-salary-payment-list',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    ReactiveFormsModule,
    DateInputComponent,
    FloatingFilterPanelComponent,
    MonthInputComponent,
    PageSizeSelectComponent,
    DataGridComponent,
    DataGridCellDirective,
    DataGridContextMenuDirective
  ],
  templateUrl: './salary-payment-list.component.html',
  styleUrl: './salary-payment-list.component.css'
})
export class SalaryPaymentListComponent implements OnInit {
  payments: SalaryPayment[] = [];
  filterForm: FormGroup;
  loading = false;
  loadingMore = false;
  page = 0;
  pageSize = LIST_PAGE_SIZE;
  hasMore = false;
  totalElements = 0;
  visibleCount = 0;
  columnFiltered = false;

  readonly columns: DataGridColumn<SalaryPayment>[] = [
    {
      key: 'teacherName',
      header: 'Teacher',
      filterPlaceholder: 'Filter teacher…',
      value: (row) => row.teacherName || '',
      minWidth: 160
    },
    {
      key: 'paymentDate',
      header: 'Payment date',
      sortKind: 'date',
      filterPlaceholder: 'Filter date…',
      value: (row) => formatEtDate(row.paymentDate) || row.paymentDate || '',
      sortValue: (row) => row.paymentDate || '',
      width: '9rem'
    },
    {
      key: 'paymentMonth',
      header: 'Month',
      sortKind: 'date',
      filterPlaceholder: 'Filter month…',
      value: (row) => row.paymentMonth || '',
      width: '8rem'
    },
    {
      key: 'amountPaid',
      header: 'Amount',
      sortKind: 'number',
      filterPlaceholder: 'Filter amount…',
      value: (row) => Number(row.amountPaid ?? 0),
      width: '8rem'
    },
    {
      key: 'paymentMethod',
      header: 'Method',
      filterType: 'select',
      filterOptions: [
        { label: 'Cash', value: 'CASH' },
        { label: 'Online', value: 'ONLINE' },
        { label: 'Bank Transfer', value: 'BANK_TRANSFER' }
      ],
      value: (row) => row.paymentMethod || '',
      width: '8rem'
    },
    {
      key: 'referenceNumber',
      header: 'Reference',
      filterPlaceholder: 'Filter reference…',
      value: (row) => row.referenceNumber || '',
      width: '9rem'
    },
    {
      key: 'actions',
      header: 'Actions',
      type: 'actions'
    }
  ];

  constructor(
    private salaryPaymentService: SalaryPaymentService,
    private fb: FormBuilder,
    private toast: ToastService,
    public auth: AuthService
  ) {
    this.filterForm = this.fb.group({
      teacherName: [''],
      referenceNumber: [''],
      paymentMonth: [''],
      paidFrom: [''],
      paidTo: ['']
    });
  }

  ngOnInit(): void {
    this.reload();
  }

  hasActiveListFilters(): boolean {
    const raw = this.filterForm.getRawValue();
    return !!(
      String(raw.teacherName || '').trim() ||
      String(raw.referenceNumber || '').trim() ||
      raw.paymentMonth ||
      raw.paidFrom ||
      raw.paidTo
    );
  }

  applyFilters(): void {
    this.reload();
  }

  clearFilters(): void {
    this.filterForm.reset({
      teacherName: '',
      referenceNumber: '',
      paymentMonth: '',
      paidFrom: '',
      paidTo: ''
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
    this.payments = [];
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

  methodLabel(method: string | null | undefined): string {
    switch (method) {
      case 'CASH':
        return 'Cash';
      case 'ONLINE':
        return 'Online';
      case 'BANK_TRANSFER':
        return 'Bank Transfer';
      default:
        return method || '—';
    }
  }

  deletePayment(payment: SalaryPayment): void {
    if (!payment.deletable || payment.id == null) {
      return;
    }
    if (!confirm(`Delete salary payment for ${payment.paymentMonth}? Only the latest month can be removed.`)) {
      return;
    }
    this.salaryPaymentService.deletePayment(payment.id).subscribe({
      next: () => this.reload(),
      error: (error) => {
        console.error('Error deleting salary payment:', error);
        this.toast.error(error.error?.message || 'Could not delete salary payment');
      }
    });
  }

  private loadPage(append: boolean): void {
    this.loading = !append;
    this.loadingMore = append;
    const raw = this.filterForm.getRawValue();
    this.salaryPaymentService.searchPayments({
      page: this.page,
      size: this.pageSize,
      teacherName: raw.teacherName,
      referenceNumber: raw.referenceNumber,
      paymentMonth: raw.paymentMonth,
      paidFrom: raw.paidFrom || null,
      paidTo: raw.paidTo || null
    }).subscribe({
      next: (response) => {
        this.payments = append ? [...this.payments, ...response.content] : response.content;
        this.hasMore = response.hasNext;
        this.totalElements = response.totalElements;
        this.page = response.page + 1;
        this.loading = false;
        this.loadingMore = false;
      },
      error: (error) => {
        console.error('Error loading salary payments:', error);
        this.loading = false;
        this.loadingMore = false;
      }
    });
  }
}
