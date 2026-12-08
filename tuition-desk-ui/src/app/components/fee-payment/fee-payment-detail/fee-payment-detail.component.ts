import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FeePayment } from '../../../models/fee-payment.model';
import { AuthService } from '../../../services/auth.service';
import { FeePaymentService } from '../../../services/fee-payment.service';
import { ToastService } from '../../../services/toast.service';
import { EtDatePipe } from '../../../shared/date/et-date.pipe';

@Component({
  selector: 'app-fee-payment-detail',
  standalone: true,
  imports: [CommonModule, RouterLink, EtDatePipe],
  templateUrl: './fee-payment-detail.component.html',
  styleUrl: './fee-payment-detail.component.css'
})
export class FeePaymentDetailComponent implements OnInit {
  payment: FeePayment | null = null;
  loading = false;
  downloading = false;

  constructor(
    private route: ActivatedRoute,
    private feePaymentService: FeePaymentService,
    public auth: AuthService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) {
      this.toast.error('Payment not found');
      return;
    }
    this.loadPayment(id);
  }

  downloadReceipt(): void {
    if (!this.payment?.id || this.downloading) {
      return;
    }
    this.downloading = true;
    this.feePaymentService.downloadReceipt(this.payment).subscribe({
      next: () => {
        this.downloading = false;
      },
      error: (error) => {
        console.error('Error downloading receipt:', error);
        this.downloading = false;
        this.toast.error(error.error?.message || 'Could not download receipt');
      }
    });
  }

  private loadPayment(id: number): void {
    this.loading = true;
    this.feePaymentService.getPaymentById(id).subscribe({
      next: (payment) => {
        this.payment = payment;
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading payment:', error);
        this.toast.error('Could not load payment');
        this.loading = false;
      }
    });
  }
}
