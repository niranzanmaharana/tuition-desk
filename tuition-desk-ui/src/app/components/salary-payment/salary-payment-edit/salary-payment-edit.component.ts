import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { SalaryPayment } from '../../../models/salary-payment.model';
import { SalaryPaymentService } from '../../../services/salary-payment.service';
import { ToastService } from '../../../services/toast.service';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { toApiDate } from '../../../shared/date/date-format';

@Component({
  selector: 'app-salary-payment-edit',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, DateInputComponent],
  templateUrl: './salary-payment-edit.component.html',
  styleUrl: './salary-payment-edit.component.css'
})
export class SalaryPaymentEditComponent implements OnInit {
  payment: SalaryPayment | null = null;
  editForm: FormGroup;
  maxAmount: number | null = null;
  loading = false;
  saving = false;
  submitted = false;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private fb: FormBuilder,
    private salaryPaymentService: SalaryPaymentService,
    private toast: ToastService
  ) {
    this.editForm = this.fb.group({
      amountPaid: [null, [Validators.required, Validators.min(0.01)]],
      paymentDate: [null, Validators.required],
      paymentMethod: ['CASH', Validators.required],
      referenceNumber: [''],
      notes: ['']
    });
  }

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) {
      this.toast.error('Salary payment not found');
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
    const payload: SalaryPayment = {
      staffUserId: this.payment.staffUserId,
      amountPaid: Number(raw.amountPaid),
      paymentDate: toApiDate(raw.paymentDate) || this.payment.paymentDate,
      paymentMethod: raw.paymentMethod,
      referenceNumber: raw.referenceNumber || null,
      notes: raw.notes || null
    };

    this.salaryPaymentService.updatePayment(this.payment.id, payload).subscribe({
      next: (updated) => this.router.navigate(['/salaries', updated.id]),
      error: (error) => {
        this.saving = false;
        this.toast.error(error.error?.message || error.error || 'Could not update salary payment');
      }
    });
  }

  private loadPayment(id: number): void {
    this.loading = true;
    this.salaryPaymentService.getPaymentById(id).subscribe({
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
          referenceNumber: payment.referenceNumber || '',
          notes: payment.notes || ''
        });
        this.resolveMaxAmount(payment);
      },
      error: (error) => {
        this.toast.error(error.error?.message || 'Could not load salary payment');
        this.loading = false;
      }
    });
  }

  private resolveMaxAmount(payment: SalaryPayment): void {
    this.salaryPaymentService.getAllocationInfo(payment.staffUserId).subscribe({
      next: (allocation) => {
        const monthlySalary = Number(allocation.monthlySalary) || 0;
        this.salaryPaymentService.getPaymentsByStaffUserId(payment.staffUserId).subscribe({
          next: (payments) => {
            const otherPaid = payments
              .filter((row) => row.paymentMonth === payment.paymentMonth && row.id !== payment.id)
              .reduce((sum, row) => sum + Number(row.amountPaid || 0), 0);
            this.maxAmount = Math.max(0, Math.round((monthlySalary - otherPaid) * 100) / 100);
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
