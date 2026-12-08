import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { SalaryPayment } from '../../../models/salary-payment.model';
import { AuthService } from '../../../services/auth.service';
import { SalaryPaymentService } from '../../../services/salary-payment.service';
import { ToastService } from '../../../services/toast.service';
import { EtDatePipe } from '../../../shared/date/et-date.pipe';

@Component({
  selector: 'app-salary-payment-detail',
  standalone: true,
  imports: [CommonModule, RouterLink, EtDatePipe],
  templateUrl: './salary-payment-detail.component.html',
  styleUrl: './salary-payment-detail.component.css'
})
export class SalaryPaymentDetailComponent implements OnInit {
  payment: SalaryPayment | null = null;
  loading = false;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private salaryPaymentService: SalaryPaymentService,
    public auth: AuthService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) {
      this.toast.error('Salary payment not found');
      return;
    }
    this.loadPayment(id);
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

  deletePayment(): void {
    if (!this.payment?.id || !this.payment.deletable) {
      return;
    }
    if (!confirm(`Delete salary payment for ${this.payment.paymentMonth}? Only the latest month can be removed.`)) {
      return;
    }
    this.salaryPaymentService.deletePayment(this.payment.id).subscribe({
      next: () => this.router.navigate(['/salaries']),
      error: (error) => {
        this.toast.error(error.error?.message || 'Could not delete salary payment');
      }
    });
  }

  private loadPayment(id: number): void {
    this.loading = true;
    this.salaryPaymentService.getPaymentById(id).subscribe({
      next: (payment) => {
        this.payment = payment;
        this.loading = false;
      },
      error: (error) => {
        this.toast.error(error.error?.message || 'Could not load salary payment');
        this.loading = false;
      }
    });
  }
}
