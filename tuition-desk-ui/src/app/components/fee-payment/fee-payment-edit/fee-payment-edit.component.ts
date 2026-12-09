import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FeePayment } from '../../../models/fee-payment.model';
import { FeePaymentService } from '../../../services/fee-payment.service';
import { ToastService } from '../../../services/toast.service';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { toApiDate } from '../../../shared/date/date-format';

@Component({
  selector: 'app-fee-payment-edit',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, DateInputComponent],
  templateUrl: './fee-payment-edit.component.html',
  styleUrl: './fee-payment-edit.component.css'
})
export class FeePaymentEditComponent implements OnInit {
  payment: FeePayment | null = null;
  editForm: FormGroup;
  maxAmount: number | null = null;
  loading = false;
  saving = false;
  submitted = false;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private fb: FormBuilder,
    private feePaymentService: FeePaymentService,
    private toast: ToastService
  ) {
    this.editForm = this.fb.group({
      amountPaid: [null, [Validators.required, Validators.min(0.01)]],
      paymentDate: [null, Validators.required],
      paymentMethod: ['CASH', Validators.required],
      notes: ['']
    });
  }

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) {
      this.toast.error('Payment not found');
      return;
    }
    this.loadPayment(id);
  }

  onSubmit(): void {
    this.submitted = true;
    if (!this.payment?.id || this.editForm.invalid || this.saving) {
      this.editForm.markAllAsTouched();
      return;
    }

    this.saving = true;
    const raw = this.editForm.getRawValue();
    const payload: FeePayment = {
      studentId: this.payment.studentId,
      amountPaid: Number(raw.amountPaid),
      paymentDate: toApiDate(raw.paymentDate) || this.payment.paymentDate,
      paymentMethod: raw.paymentMethod,
      notes: raw.notes || undefined
    };

    this.feePaymentService.updatePayment(this.payment.id, payload).subscribe({
      next: (updated) => this.router.navigate(['/fees', updated.id]),
      error: (error) => {
        this.saving = false;
        this.toast.error(error.error?.message || error.error || 'Could not update payment');
      }
    });
  }

  private loadPayment(id: number): void {
    this.loading = true;
    this.feePaymentService.getPaymentById(id).subscribe({
      next: (payment) => {
        if (!payment.deletable) {
          this.toast.error('Only the newest receipt for the latest payment month can be edited.');
          this.loading = false;
          return;
        }
        this.payment = payment;
        this.editForm.reset({
          amountPaid: payment.amountPaid,
          paymentDate: payment.paymentDate,
          paymentMethod: payment.paymentMethod || 'CASH',
          notes: payment.notes || ''
        });
        this.resolveMaxAmount(payment);
      },
      error: (error) => {
        this.toast.error(error.error?.message || 'Could not load payment');
        this.loading = false;
      }
    });
  }

  private resolveMaxAmount(payment: FeePayment): void {
    this.feePaymentService.getAllocationInfo(payment.studentId).subscribe({
      next: (allocation) => {
        const monthlyFee = Number(allocation.monthlyFee) || 0;
        this.feePaymentService.getPaymentsByStudentId(payment.studentId).subscribe({
          next: (payments) => {
            const otherPaid = payments
              .filter((row) => row.paymentMonth === payment.paymentMonth && row.id !== payment.id)
              .reduce((sum, row) => sum + Number(row.amountPaid || 0), 0);
            this.maxAmount = Math.max(0, Math.round((monthlyFee - otherPaid) * 100) / 100);
            this.editForm.get('amountPaid')?.setValidators([
              Validators.required,
              Validators.min(0.01),
              Validators.max(this.maxAmount)
            ]);
            this.editForm.get('amountPaid')?.updateValueAndValidity();
            this.loading = false;
          },
          error: () => {
            this.maxAmount = Number(payment.amountPaid) || null;
            this.loading = false;
          }
        });
      },
      error: () => {
        this.maxAmount = Number(payment.amountPaid) || null;
        this.loading = false;
      }
    });
  }
}
