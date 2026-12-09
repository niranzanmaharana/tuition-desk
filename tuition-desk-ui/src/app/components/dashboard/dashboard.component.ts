import { CurrencyPipe, DecimalPipe, NgClass, NgIf } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DashboardSummary, DashboardTrend } from '../../models/report.model';
import { AuthService } from '../../services/auth.service';
import { ReportService } from '../../services/report.service';
import { ToastService } from '../../services/toast.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [NgIf, NgClass, RouterLink, CurrencyPipe, DecimalPipe],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit {
  private readonly reports = inject(ReportService);
  private readonly toast = inject(ToastService);
  readonly auth = inject(AuthService);

  summary: DashboardSummary | null = null;
  loading = false;
  monthKey = this.currentMonthKey();

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.reports.getDashboardSummary(this.monthKey).subscribe({
      next: summary => {
        this.summary = summary;
        this.monthKey = summary.month;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.toast.error(err?.error?.message || 'Could not load dashboard');
      }
    });
  }

  prevMonth(): void {
    this.shiftMonth(-1);
  }

  nextMonth(): void {
    this.shiftMonth(1);
  }

  get collectionRate(): number {
    if (!this.summary || this.summary.expectedFeesThisMonth <= 0) {
      return 0;
    }
    return Math.min(
      100,
      Math.round((this.summary.collectionThisMonth / this.summary.expectedFeesThisMonth) * 100)
    );
  }

  get dueStudents(): number {
    if (!this.summary) {
      return 0;
    }
    return this.summary.studentsPaid + this.summary.studentsPartial + this.summary.studentsPending;
  }

  trendClass(trend?: DashboardTrend | null): string {
    if (!trend || Math.abs(trend.delta) < 0.0001) {
      return 'flat';
    }
    const up = trend.delta > 0;
    const good = trend.positiveIsGood ? up : !up;
    return good ? 'up' : 'down';
  }

  trendIcon(trend?: DashboardTrend | null): string {
    if (!trend || Math.abs(trend.delta) < 0.0001) {
      return 'fa-minus';
    }
    return trend.delta > 0 ? 'fa-arrow-trend-up' : 'fa-arrow-trend-down';
  }

  trendPercent(trend?: DashboardTrend | null): string {
    if (!trend || trend.percentChange == null) {
      return '0%';
    }
    const value = Math.abs(trend.percentChange);
    const rounded = value >= 10 ? value.toFixed(0) : value.toFixed(1);
    const sign = trend.delta > 0 ? '+' : trend.delta < 0 ? '−' : '';
    return `${sign}${rounded}%`;
  }

  private shiftMonth(delta: number): void {
    const [y, m] = this.monthKey.split('-').map(Number);
    const date = new Date(y, m - 1 + delta, 1);
    const month = String(date.getMonth() + 1).padStart(2, '0');
    this.monthKey = `${date.getFullYear()}-${month}`;
    this.load();
  }

  private currentMonthKey(): string {
    const now = new Date();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    return `${now.getFullYear()}-${month}`;
  }
}
