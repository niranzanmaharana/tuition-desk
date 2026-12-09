import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { SalaryAllocationInfo } from '../../../models/salary-allocation.model';
import { PaymentSheetCell, SalarySheet, SalarySheetRow } from '../../../models/report.model';
import { SalaryPayment } from '../../../models/salary-payment.model';
import { AuthService } from '../../../services/auth.service';
import { ReportService } from '../../../services/report.service';
import { SalaryPaymentService } from '../../../services/salary-payment.service';
import { ToastService } from '../../../services/toast.service';
import { formatEtDate, toApiDate } from '../../../shared/date/date-format';
import { FloatingFilterPanelComponent } from '../../../shared/floating-filter-panel/floating-filter-panel.component';

interface PayDialogContext {
  row: SalarySheetRow;
  targetMonth: string;
  targetMonthLabel: string;
  allocation: SalaryAllocationInfo;
  coverMonths: string[];
  suggestedAmount: number;
}

@Component({
  selector: 'app-salary-sheet',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, FloatingFilterPanelComponent],
  templateUrl: './salary-sheet.component.html',
  styleUrls: [
    '../reports-dashboard/reports-dashboard.component.css',
    './salary-sheet.component.css'
  ]
})
export class SalarySheetComponent implements OnInit {
  salarySheet: SalarySheet | null = null;
  loading = false;
  staffColWidthPx = 160;
  appliedYear = new Date().getFullYear();

  filterForm: FormGroup;
  payForm: FormGroup;
  payDialog: PayDialogContext | null = null;
  payLoading = false;
  payOpening = false;
  detailRow: SalarySheetRow | null = null;

  constructor(
    private reportService: ReportService,
    private salaryPaymentService: SalaryPaymentService,
    private fb: FormBuilder,
    public auth: AuthService,
    private toast: ToastService
  ) {
    this.filterForm = this.fb.group({
      year: [new Date().getFullYear()]
    });
    this.payForm = this.fb.group({
      amountPaid: ['', [Validators.required, Validators.min(0.01)]],
      paymentMethod: ['CASH', Validators.required],
      notes: ['']
    });
  }

  ngOnInit(): void {
    this.loadSalarySheet();
  }

  hasActiveListFilters(): boolean {
    return this.currentFilterYear() !== new Date().getFullYear();
  }

  applyFilters(): void {
    this.reload();
  }

  clearFilters(): void {
    this.filterForm.reset({ year: new Date().getFullYear() });
    this.reload();
  }

  reload(): void {
    this.loadSalarySheet();
  }

  loadSalarySheet(): void {
    this.loading = true;
    const year = Number(this.filterForm.get('year')?.value) || new Date().getFullYear();
    this.appliedYear = year;

    this.reportService.getSalarySheet(year).subscribe({
      next: (data) => {
        this.salarySheet = data;
        this.staffColWidthPx = this.computeStaffColWidth(data?.rows ?? []);
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading salary sheet:', error);
        this.toast.error(error.error?.message || 'Could not load salary sheet');
        this.loading = false;
      }
    });
  }

  formatMonthLabel(month: string | null | undefined): string {
    if (!month || !/^\d{4}-\d{2}$/.test(month)) {
      return month || '—';
    }
    const [year, mon] = month.split('-').map(Number);
    return new Date(year, mon - 1, 1).toLocaleDateString(undefined, { month: 'short', year: 'numeric' });
  }

  formatDateLabel(date: string | null | undefined): string {
    return formatEtDate(date) || date || '—';
  }

  staffMeta(row: SalarySheetRow): string {
    const parts: string[] = [];
    if (row.monthlySalary != null) {
      parts.push(`₹${Number(row.monthlySalary).toFixed(0)}/mo`);
    }
    if (row.joinDate) {
      parts.push(`Joined ${formatEtDate(row.joinDate)}`);
    }
    if (row.salaryStartMonth) {
      parts.push(`Salary from ${this.formatMonthLabel(row.salaryStartMonth)}`);
    }
    if (row.contactNumber) {
      parts.push(row.contactNumber);
    }
    return parts.join(' · ');
  }

  spilloverNote(row: SalarySheetRow): string {
    if (!row.outsideYearMonths?.length) {
      return '';
    }
    const months = row.outsideYearMonths.map((m) => this.formatMonthLabel(m)).join(', ');
    const amount =
      row.outsideYearAmount != null ? Number(row.outsideYearAmount).toFixed(0) : null;
    return amount != null
      ? `Also paid outside this year: ${months} (₹${amount})`
      : `Also paid outside this year: ${months}`;
  }

  currentFilterYear(): number {
    return Number(this.filterForm.get('year')?.value) || new Date().getFullYear();
  }

  canShiftYear(delta: number): boolean {
    const next = this.currentFilterYear() + delta;
    return next >= 2020 && next <= 2100;
  }

  shiftYear(delta: number): void {
    if (!this.canShiftYear(delta)) {
      return;
    }
    this.filterForm.patchValue({ year: this.currentFilterYear() + delta });
  }

  canPayCell(cell: PaymentSheetCell): boolean {
    return (
      this.auth.canWriteFeature(this.auth.features.FEATURE_SALARY_RECORD) &&
      (cell.status === 'PENDING' || cell.status === 'PARTIAL')
    );
  }

  openStaffDetails(row: SalarySheetRow, event?: Event): void {
    event?.stopPropagation();
    this.detailRow = row;
  }

  closeStaffDetails(): void {
    this.detailRow = null;
  }

  openPayDialog(row: SalarySheetRow, cell: PaymentSheetCell, event?: Event): void {
    event?.stopPropagation();
    if (!this.canPayCell(cell) || this.payOpening) {
      return;
    }

    this.payOpening = true;
    this.salaryPaymentService.getAllocationInfo(row.staffUserId).subscribe({
      next: (allocation) => {
        this.payOpening = false;
        const openMonth = allocation.nextPaymentMonth;
        const monthlySalary = Number(allocation.monthlySalary) || Number(row.monthlySalary) || 0;
        const openRemaining =
          allocation.openMonthRemaining != null && Number(allocation.openMonthRemaining) > 0
            ? Number(allocation.openMonthRemaining)
            : monthlySalary;

        if (!openMonth || monthlySalary <= 0) {
          this.toast.error('Could not determine the open salary month for this staff member.');
          return;
        }

        if (cell.month !== openMonth) {
          this.toast.error(
            `${row.staffUserName}: record ${this.formatMonthLabel(openMonth)} first` +
              ` (₹${this.roundMoney(openRemaining).toFixed(2)} still due), then record later months separately.`
          );
          return;
        }

        const suggestedAmount = this.roundMoney(openRemaining);
        this.payDialog = {
          row,
          targetMonth: openMonth,
          targetMonthLabel: this.formatMonthLabel(openMonth),
          allocation,
          coverMonths: [openMonth],
          suggestedAmount
        };
        this.payForm.reset({
          amountPaid: suggestedAmount,
          paymentMethod: 'CASH',
          notes: ''
        });
        this.payForm.get('amountPaid')?.setValidators([
          Validators.required,
          Validators.min(0.01),
          Validators.max(suggestedAmount)
        ]);
        this.payForm.get('amountPaid')?.updateValueAndValidity();
      },
      error: (error) => {
        this.payOpening = false;
        this.toast.error(error.error?.message || error.error || 'Could not prepare salary payment');
      }
    });
  }

  closePayDialog(): void {
    if (this.payLoading) {
      return;
    }
    this.payDialog = null;
    this.payForm.reset({
      amountPaid: '',
      paymentMethod: 'CASH',
      notes: ''
    });
  }

  submitPayDialog(): void {
    if (!this.payDialog || this.payForm.invalid || this.payLoading) {
      this.payForm.markAllAsTouched();
      return;
    }

    this.payLoading = true;
    const payload: SalaryPayment = {
      staffUserId: this.payDialog.row.staffUserId,
      amountPaid: Number(this.payForm.value.amountPaid),
      paymentMethod: this.payForm.value.paymentMethod,
      notes: this.payForm.value.notes || undefined,
      paymentDate: toApiDate(new Date())!
    };

    this.salaryPaymentService.recordPayment(payload).subscribe({
      next: () => {
        this.payLoading = false;
        this.closePayDialog();
        this.loadSalarySheet();
      },
      error: (error) => {
        console.error('Error recording salary from sheet:', error);
        this.toast.error(error.error?.message || error.error || 'Could not record salary');
        this.payLoading = false;
      }
    });
  }

  cellTitle(cell: PaymentSheetCell, row: SalarySheetRow): string {
    const joinNote = cell.joinMonth ? ' (joined this month)' : '';
    if (cell.status === 'NA') {
      return `${cell.monthLabel}: Before salary start${
        row.salaryStartMonth ? ` (${this.formatMonthLabel(row.salaryStartMonth)})` : ''
      }${joinNote}`;
    }
    if (cell.status === 'PAID') {
      const amount = cell.amountPaid != null ? Number(cell.amountPaid).toFixed(2) : '0.00';
      return `${cell.monthLabel}: Paid ₹${amount}${joinNote}`;
    }
    if (cell.status === 'PARTIAL') {
      const amount = cell.amountPaid != null ? Number(cell.amountPaid).toFixed(2) : '0.00';
      const salary = row.monthlySalary != null ? Number(row.monthlySalary).toFixed(2) : null;
      const base = salary
        ? `${cell.monthLabel}: Partial ₹${amount} of ₹${salary}${joinNote}`
        : `${cell.monthLabel}: Partial ₹${amount}${joinNote}`;
      return !this.canPayCell(cell) ? base : `${base} — click to pay`;
    }
    if (!this.canPayCell(cell)) {
      return `${cell.monthLabel}: Pending${joinNote}`;
    }
    return `${cell.monthLabel}: Pending — click to pay${joinNote}`;
  }

  private listMonthsInclusive(startMonth: string, endMonth: string): string[] {
    const months: string[] = [];
    let cursor = startMonth;
    let safety = 0;
    while (cursor <= endMonth && safety < 120) {
      months.push(cursor);
      cursor = this.addMonths(cursor, 1);
      safety++;
    }
    return months;
  }

  private addMonths(monthKey: string, count: number): string {
    const [year, month] = monthKey.split('-').map(Number);
    const date = new Date(year, month - 1 + count, 1);
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
  }

  private roundMoney(value: number): number {
    return Math.round((value + Number.EPSILON) * 100) / 100;
  }

  private computeStaffColWidth(rows: SalarySheetRow[]): number {
    const header = 'Staff';
    let longest = header.length;
    for (const row of rows) {
      longest = Math.max(longest, (row.staffUserName || '').length);
    }
    const px = Math.ceil(longest * 8.2) + 36;
    return Math.min(320, Math.max(132, px));
  }
}
