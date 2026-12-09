import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../services/auth.service';
import { ReportService } from '../../../services/report.service';
import { CourseService } from '../../../services/course.service';
import { BatchService } from '../../../services/batch.service';
import { FeePaymentService } from '../../../services/fee-payment.service';
import { ToastService } from '../../../services/toast.service';
import {
  MonthlyCollectionReport,
  PaymentSheet,
  PaymentSheetCell,
  PaymentSheetRow
} from '../../../models/report.model';
import { Course } from '../../../models/course.model';
import { Batch } from '../../../models/batch.model';
import { PaymentAllocationInfo } from '../../../models/payment-allocation.model';
import { FeePayment } from '../../../models/fee-payment.model';
import { formatEtDate, toApiDate } from '../../../shared/date/date-format';
import { FloatingFilterPanelComponent } from '../../../shared/floating-filter-panel/floating-filter-panel.component';

interface PayDialogContext {
  row: PaymentSheetRow;
  targetMonth: string;
  targetMonthLabel: string;
  allocation: PaymentAllocationInfo;
  coverMonths: string[];
  suggestedAmount: number;
}

@Component({
  selector: 'app-reports-dashboard',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, FloatingFilterPanelComponent],
  templateUrl: './reports-dashboard.component.html',
  styleUrl: './reports-dashboard.component.css'
})
export class ReportsDashboardComponent implements OnInit {
  paymentSheet: PaymentSheet | null = null;
  monthlyCollectionReport: MonthlyCollectionReport | null = null;
  loading = false;
  selectedView: 'sheet' | 'collection' = 'sheet';
  appliedYear = new Date().getFullYear();
  private readonly defaultView: 'sheet' | 'collection';
  courses: Course[] = [];
  batches: Batch[] = [];
  /** Pixel width for the sticky student column, sized to the longest name. */
  studentColWidthPx = 160;

  filterForm: FormGroup;
  payForm: FormGroup;
  payDialog: PayDialogContext | null = null;
  payLoading = false;
  payOpening = false;
  detailRow: PaymentSheetRow | null = null;

  constructor(
    private reportService: ReportService,
    private courseService: CourseService,
    private batchService: BatchService,
    private feePaymentService: FeePaymentService,
    private fb: FormBuilder,
    public auth: AuthService,
    private toast: ToastService
  ) {
    this.defaultView = this.auth.hasFeature(this.auth.features.FEATURE_FEE_SHEET)
      ? 'sheet'
      : 'collection';
    this.selectedView = this.defaultView;
    this.filterForm = this.fb.group({
      year: [new Date().getFullYear()],
      view: [this.defaultView],
      courseId: [''],
      batchId: [''],
      enrollmentStatus: ['ALL']
    });
    this.payForm = this.fb.group({
      amountPaid: ['', [Validators.required, Validators.min(0.01)]],
      paymentMethod: ['CASH', Validators.required],
      notes: ['']
    });
  }

  ngOnInit(): void {
    this.loadCourses();
    this.loadBatches();
    this.reload();
    this.filterForm.get('courseId')?.valueChanges.subscribe((courseId) => {
      this.filterForm.patchValue({ batchId: '' }, { emitEvent: false });
      this.loadBatches(courseId ? Number(courseId) : undefined);
    });
  }

  hasActiveListFilters(): boolean {
    const raw = this.filterForm.getRawValue();
    return (
      Number(raw.year) !== new Date().getFullYear() ||
      raw.view !== this.defaultView ||
      !!String(raw.courseId || '').trim() ||
      !!String(raw.batchId || '').trim() ||
      (raw.enrollmentStatus && raw.enrollmentStatus !== 'ALL')
    );
  }

  applyFilters(): void {
    this.selectedView = this.filterForm.get('view')?.value || this.defaultView;
    this.reload();
  }

  clearFilters(): void {
    this.filterForm.reset({
      year: new Date().getFullYear(),
      view: this.defaultView,
      courseId: '',
      batchId: '',
      enrollmentStatus: 'ALL'
    });
    this.selectedView = this.defaultView;
    this.loadBatches();
    this.reload();
  }

  reload(): void {
    this.appliedYear = Number(this.filterForm.get('year')?.value) || new Date().getFullYear();
    if (this.selectedView === 'sheet') {
      this.loadPaymentSheet();
    } else {
      this.loadMonthlyCollectionReport();
    }
  }

  loadCourses(): void {
    this.courseService.getActiveCourses().subscribe({
      next: (data) => {
        this.courses = data ?? [];
      },
      error: (error) => {
        console.error('Error loading courses:', error);
        this.courses = [];
      }
    });
  }

  loadBatches(courseId?: number): void {
    const request$ =
      courseId != null
        ? this.batchService.getAllBatches(courseId)
        : this.batchService.getActiveBatches();

    request$.subscribe({
      next: (data) => {
        this.batches = (data ?? []).filter((b) => b.status !== 'INACTIVE');
      },
      error: (error) => {
        console.error('Error loading batches:', error);
        this.batches = [];
      }
    });
  }

  loadPaymentSheet(): void {
    this.loading = true;
    const year = Number(this.filterForm.get('year')?.value) || new Date().getFullYear();
    const courseRaw = this.filterForm.get('courseId')?.value;
    const batchRaw = this.filterForm.get('batchId')?.value;
    const enrollmentStatus = this.filterForm.get('enrollmentStatus')?.value || 'ALL';

    this.reportService
      .getPaymentSheet({
        year,
        courseId: courseRaw !== '' && courseRaw != null ? Number(courseRaw) : null,
        batchId: batchRaw !== '' && batchRaw != null ? Number(batchRaw) : null,
        enrollmentStatus
      })
      .subscribe({
        next: (data) => {
          this.paymentSheet = data;
          this.studentColWidthPx = this.computeStudentColWidth(data?.rows ?? []);
          this.loading = false;
        },
        error: (error) => {
          console.error('Error loading payment sheet:', error);
          this.toast.error(error.error?.message || 'Could not load payment sheet');
          this.loading = false;
        }
      });
  }

  loadMonthlyCollectionReport(): void {
    this.loading = true;
    const year = Number(this.filterForm.get('year')?.value) || new Date().getFullYear();
    const month = `${year}-${String(new Date().getMonth() + 1).padStart(2, '0')}`;

    this.reportService.getMonthlyCollectionReport(month, year).subscribe({
      next: (data) => {
        this.monthlyCollectionReport = data;
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading monthly collection:', error);
        this.toast.error(error.error?.message || 'Could not load collection report');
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

  studentMeta(row: PaymentSheetRow): string {
    if (row.enrolled === false) {
      const parts: string[] = ['Registered only'];
      if (row.classGrade) {
        parts.push(row.classGrade);
      }
      return parts.join(' · ');
    }
    const parts: string[] = [];
    if (row.rollNumber != null) {
      parts.push(`#${row.rollNumber}`);
    }
    if (row.classGrade) {
      parts.push(row.classGrade);
    }
    if (row.courseName) {
      parts.push(row.courseName);
    }
    if (row.batchName) {
      parts.push(row.batchName);
    }
    if (row.joiningDate) {
      parts.push(`Joined ${formatEtDate(row.joiningDate)}`);
    }
    if (row.feeStartMonth) {
      parts.push(`Fees from ${this.formatMonthLabel(row.feeStartMonth)}`);
    }
    return parts.join(' · ');
  }

  spilloverNote(row: PaymentSheetRow): string {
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

  canPayCell(cell: PaymentSheetCell, row: PaymentSheetRow): boolean {
    return (
      this.auth.canWriteFeature(this.auth.features.FEATURE_FEE_RECORD) &&
      row.enrolled !== false &&
      (cell.status === 'PENDING' || cell.status === 'PARTIAL')
    );
  }

  openStudentDetails(row: PaymentSheetRow, event?: Event): void {
    event?.stopPropagation();
    this.detailRow = row;
  }

  closeStudentDetails(): void {
    this.detailRow = null;
  }

  formatDateLabel(date: string | null | undefined): string {
    return formatEtDate(date) || date || '—';
  }

  openPayDialog(row: PaymentSheetRow, cell: PaymentSheetCell, event?: Event): void {
    event?.stopPropagation();
    if (!this.canPayCell(cell, row) || this.payOpening) {
      return;
    }

    this.payOpening = true;
    this.feePaymentService.getAllocationInfo(row.studentId).subscribe({
      next: (allocation) => {
        this.payOpening = false;
        const openMonth = allocation.nextPaymentMonth;
        const monthlyFee = Number(allocation.monthlyFee) || Number(row.monthlyFee) || 0;
        const openRemaining =
          allocation.openMonthRemaining != null && Number(allocation.openMonthRemaining) > 0
            ? Number(allocation.openMonthRemaining)
            : monthlyFee;

        if (!openMonth || monthlyFee <= 0) {
          this.toast.error('Could not determine the open fee month for this student.');
          return;
        }

        if (cell.month !== openMonth) {
          this.toast.error(
            `${row.studentName}: record ${this.formatMonthLabel(openMonth)} first` +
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
        this.toast.error(error.error?.message || error.error || 'Could not prepare payment');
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
    const amount = Number(this.payForm.value.amountPaid);
    const payload: FeePayment = {
      studentId: this.payDialog.row.studentId,
      amountPaid: amount,
      paymentMethod: this.payForm.value.paymentMethod,
      notes: this.payForm.value.notes || undefined,
      paymentDate: toApiDate(new Date())!
    };
    this.feePaymentService.recordPayment(payload).subscribe({
        next: (payments) => {
          this.feePaymentService.downloadReceipts(payments).subscribe({
            next: () => {
              this.payLoading = false;
              this.closePayDialog();
              this.loadPaymentSheet();
            },
            error: () => {
              this.payLoading = false;
              this.closePayDialog();
              this.loadPaymentSheet();
            }
          });
        },
        error: (error) => {
          console.error('Error recording payment from sheet:', error);
          this.toast.error(error.error?.message || error.error || 'Could not record payment');
          this.payLoading = false;
        }
      });
  }

  cellTitle(cell: PaymentSheetCell, row: PaymentSheetRow): string {
    if (row.enrolled === false) {
      return `${cell.monthLabel}: Not enrolled (registered only)`;
    }
    const joinNote = cell.joinMonth ? ' (joined this month)' : '';
    if (cell.status === 'NA') {
      return `${cell.monthLabel}: Before fee start${
        row.feeStartMonth ? ` (${this.formatMonthLabel(row.feeStartMonth)})` : ''
      }${joinNote}`;
    }
    if (cell.status === 'PAID') {
      const amount = cell.amountPaid != null ? Number(cell.amountPaid).toFixed(2) : '0.00';
      return `${cell.monthLabel}: Paid ₹${amount}${joinNote}`;
    }
    if (cell.status === 'PARTIAL') {
      const amount = cell.amountPaid != null ? Number(cell.amountPaid).toFixed(2) : '0.00';
      const fee = row.monthlyFee != null ? Number(row.monthlyFee).toFixed(2) : null;
      const base = fee
        ? `${cell.monthLabel}: Partial ₹${amount} of ₹${fee}${joinNote}`
        : `${cell.monthLabel}: Partial ₹${amount}${joinNote}`;
      return `${base} — click to pay`;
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

  private computeStudentColWidth(rows: PaymentSheetRow[]): number {
    const header = 'Student';
    let longest = header.length;
    for (const row of rows) {
      const nameLen = (row.studentName || '').length;
      const badgeExtra = row.enrolled === false ? 10 : 0;
      longest = Math.max(longest, nameLen + badgeExtra);
    }
    const px = Math.ceil(longest * 8.2) + 36;
    return Math.min(320, Math.max(132, px));
  }
}
