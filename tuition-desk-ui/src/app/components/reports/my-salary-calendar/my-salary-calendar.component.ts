import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { MySalaryReport, PaymentSheetCell } from '../../../models/report.model';
import { ReportService } from '../../../services/report.service';
import { ToastService } from '../../../services/toast.service';
import { formatEtDate } from '../../../shared/date/date-format';

const MONTH_LABELS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

@Component({
  selector: 'app-my-salary-calendar',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './my-salary-calendar.component.html',
  styleUrl: './my-salary-calendar.component.css'
})
export class MySalaryCalendarComponent implements OnInit {
  private readonly reports = inject(ReportService);
  private readonly toast = inject(ToastService);

  loading = false;
  year = new Date().getFullYear();
  report: MySalaryReport | null = null;
  cells: PaymentSheetCell[] = [];
  selectedCell: PaymentSheetCell | null = null;

  paidCount = 0;
  partialCount = 0;
  pendingCount = 0;

  ngOnInit(): void {
    this.load();
  }

  canShiftYear(delta: number): boolean {
    const next = this.year + delta;
    return next >= 2020 && next <= 2100;
  }

  shiftYear(delta: number): void {
    if (!this.canShiftYear(delta)) {
      return;
    }
    this.year += delta;
    this.selectedCell = null;
    this.load();
  }

  reload(): void {
    this.load();
  }

  openMonth(cell: PaymentSheetCell): void {
    if (cell.status === 'NA') {
      this.selectedCell = null;
      return;
    }
    this.selectedCell = cell;
  }

  closeMonth(): void {
    this.selectedCell = null;
  }

  statusLabel(status: string | undefined): string {
    switch (status) {
      case 'PAID':
        return 'Paid';
      case 'PARTIAL':
        return 'Partial';
      case 'PENDING':
        return 'Pending';
      case 'NA':
        return 'N/A';
      default:
        return status || '—';
    }
  }

  formatJoinDate(): string {
    return formatEtDate(this.report?.joinDate) || '—';
  }

  formatMonthYear(monthKey: string | null | undefined): string {
    if (!monthKey || !/^\d{4}-\d{2}$/.test(monthKey)) {
      return monthKey || '—';
    }
    const [y, m] = monthKey.split('-').map(Number);
    return new Date(y, m - 1, 1).toLocaleDateString(undefined, {
      month: 'long',
      year: 'numeric'
    });
  }

  private load(): void {
    this.loading = true;
    this.reports.getMySalarySheet(this.year).subscribe({
      next: (data) => {
        this.report = data;
        this.cells = this.buildCalendarCells(data);
        this.loading = false;
      },
      error: (error) => {
        this.loading = false;
        this.report = null;
        this.cells = [];
        this.paidCount = 0;
        this.partialCount = 0;
        this.pendingCount = 0;
        this.toast.error(error.error?.message || 'Could not load your salary');
      }
    });
  }

  /** Expand lean paid-months payload into a full Jan–Dec calendar for the year. */
  private buildCalendarCells(report: MySalaryReport): PaymentSheetCell[] {
    const paidByMonth = new Map(
      (report.paidMonths || []).map((m) => [m.month, m])
    );
    const salaryStart = report.salaryStartMonth && /^\d{4}-\d{2}$/.test(report.salaryStartMonth)
      ? report.salaryStartMonth
      : null;

    let paid = 0;
    let partial = 0;
    let pending = 0;
    const cells: PaymentSheetCell[] = [];

    for (let m = 1; m <= 12; m++) {
      const monthKey = `${report.year}-${String(m).padStart(2, '0')}`;
      const paidMonth = paidByMonth.get(monthKey);
      const joinMonth = salaryStart === monthKey;
      const beforeStart = salaryStart != null && monthKey < salaryStart;

      if (beforeStart) {
        cells.push({
          month: monthKey,
          monthLabel: MONTH_LABELS[m - 1],
          status: 'NA',
          amountPaid: 0,
          joinMonth
        });
        continue;
      }

      if (paidMonth) {
        const status = paidMonth.status === 'PARTIAL' ? 'PARTIAL' : 'PAID';
        if (status === 'PARTIAL') {
          partial++;
        } else {
          paid++;
        }
        cells.push({
          month: monthKey,
          monthLabel: paidMonth.monthLabel || MONTH_LABELS[m - 1],
          status,
          amountPaid: paidMonth.amountPaid,
          joinMonth: paidMonth.joinMonth ?? joinMonth
        });
        continue;
      }

      pending++;
      cells.push({
        month: monthKey,
        monthLabel: MONTH_LABELS[m - 1],
        status: 'PENDING',
        amountPaid: 0,
        joinMonth
      });
    }

    this.paidCount = paid;
    this.partialCount = partial;
    this.pendingCount = pending;
    return cells;
  }
}
