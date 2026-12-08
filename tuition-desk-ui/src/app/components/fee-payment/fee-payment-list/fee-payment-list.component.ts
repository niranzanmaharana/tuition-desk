import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { FeePayment } from '../../../models/fee-payment.model';
import { LIST_PAGE_SIZE } from '../../../models/page.model';
import { AuthService } from '../../../services/auth.service';
import { FeePaymentService } from '../../../services/fee-payment.service';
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
  selector: 'app-fee-payment-list',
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
    DataGridCellDirective, DataGridContextMenuDirective
  ],
  templateUrl: './fee-payment-list.component.html',
  styleUrl: './fee-payment-list.component.css'
})
export class FeePaymentListComponent implements OnInit {
  payments: FeePayment[] = [];
  filterForm: FormGroup;
  loading = false;
  loadingMore = false;
  page = 0;
  pageSize = LIST_PAGE_SIZE;
  hasMore = false;
  totalElements = 0;
  visibleCount = 0;
  columnFiltered = false;
  downloadingId: number | null = null;

  readonly columns: DataGridColumn<FeePayment>[] = [
    {
      key: 'receiptNumber',
      header: 'Receipt #',
      filterPlaceholder: 'Filter receipt…',
      value: (row) => row.receiptNumber || '',
      width: '9rem'
    },
    {
      key: 'studentName',
      header: 'Student Name',
      filterPlaceholder: 'Filter student…',
      value: (row) => row.studentName || ''
    },
    {
      key: 'paymentDate',
      header: 'Payment Date',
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
      key: 'actions',
      header: 'Actions',
      type: 'actions'
    }
  ];

  constructor(
    private feePaymentService: FeePaymentService,
    private fb: FormBuilder,
    private toast: ToastService,
    public auth: AuthService
  ) {
    this.filterForm = this.fb.group({
      studentName: [''],
      receiptNumber: [''],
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
      String(raw.studentName || '').trim() ||
      String(raw.receiptNumber || '').trim() ||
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
      studentName: '',
      receiptNumber: '',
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

  downloadReceipt(payment: FeePayment): void {
    if (payment.id == null || this.downloadingId != null) {
      return;
    }
    this.downloadingId = payment.id;
    this.feePaymentService.downloadReceipt(payment).subscribe({
      next: () => {
        this.downloadingId = null;
      },
      error: (error) => {
        console.error('Error downloading receipt:', error);
        this.downloadingId = null;
        this.toast.error(error.error?.message || 'Could not download receipt');
      }
    });
  }

  deletePayment(payment: FeePayment): void {
    if (!payment.deletable || payment.id == null) {
      return;
    }
    if (!confirm(`Delete payment for ${payment.paymentMonth}? Only the latest month can be removed.`)) {
      return;
    }

    this.feePaymentService.deletePayment(payment.id).subscribe({
      next: () => this.reload(),
      error: (error) => {
        console.error('Error deleting payment:', error);
        this.toast.error(error.error?.message || error.error || 'Error deleting payment');
      }
    });
  }

  private loadPage(append: boolean): void {
    this.loading = !append;
    this.loadingMore = append;
    const raw = this.filterForm.getRawValue();
    this.feePaymentService.searchPayments({
      page: this.page,
      size: this.pageSize,
      studentName: raw.studentName,
      receiptNumber: raw.receiptNumber,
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
        console.error('Error loading payments:', error);
        this.loading = false;
        this.loadingMore = false;
      }
    });
  }
}
