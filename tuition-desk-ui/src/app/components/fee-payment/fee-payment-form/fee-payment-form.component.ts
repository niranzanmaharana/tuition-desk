import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Subscription, debounceTime, distinctUntilChanged } from 'rxjs';
import { FeePaymentService } from '../../../services/fee-payment.service';
import { StudentService } from '../../../services/student.service';
import { ToastService } from '../../../services/toast.service';
import { Student } from '../../../models/student.model';
import { PaymentAllocationInfo } from '../../../models/payment-allocation.model';
import { toApiDate } from '../../../shared/date/date-format';

@Component({
  selector: 'app-fee-payment-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './fee-payment-form.component.html',
  styleUrl: './fee-payment-form.component.css'
})
export class FeePaymentFormComponent implements OnInit, OnDestroy {
  paymentForm: FormGroup;
  students: Student[] = [];
  allocation: PaymentAllocationInfo | null = null;
  allocationLoadFailed = false;
  maxAmount: number | null = null;
  submitted = false;
  loading = false;
  private subs = new Subscription();

  get amountExceedsRemaining(): boolean {
    if (this.maxAmount == null) {
      return false;
    }
    const amount = Number(this.paymentForm.get('amountPaid')?.value);
    return Number.isFinite(amount) && amount > this.maxAmount;
  }

  constructor(
    private fb: FormBuilder,
    private feePaymentService: FeePaymentService,
    private studentService: StudentService,
    private router: Router,
    private toast: ToastService
  ) {
    this.paymentForm = this.fb.group({
      studentId: ['', Validators.required],
      amountPaid: ['', [Validators.required, Validators.min(0.01)]],
      paymentMethod: ['CASH', Validators.required],
      notes: ['']
    });
  }

  ngOnInit(): void {
    this.loadStudents();
    this.subs.add(
      this.paymentForm.get('studentId')!.valueChanges.subscribe(() => this.refreshAllocation())
    );
    this.subs.add(
      this.paymentForm.get('amountPaid')!.valueChanges.pipe(
        debounceTime(250),
        distinctUntilChanged()
      ).subscribe(() => this.refreshAllocation())
    );
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
  }

  loadStudents(): void {
    this.studentService.getActiveStudents().subscribe({
      next: (data) => {
        this.students = data.filter((student) => student.enrolled);
      },
      error: (error) => {
        console.error('Error loading students:', error);
      }
    });
  }

  refreshAllocation(): void {
    const studentId = Number(this.paymentForm.get('studentId')!.value);
    if (!studentId) {
      this.allocation = null;
      this.allocationLoadFailed = false;
      this.maxAmount = null;
      return;
    }

    const rawAmount = this.paymentForm.get('amountPaid')!.value;
    const amount = rawAmount !== '' && rawAmount != null ? Number(rawAmount) : null;

    this.feePaymentService.getAllocationInfo(studentId, amount && amount > 0 ? amount : null).subscribe({
      next: (info) => {
        this.allocation = info;
        this.allocationLoadFailed = false;
        const remaining = Number(info.openMonthRemaining);
        this.maxAmount = Number.isFinite(remaining) && remaining > 0 ? remaining : Number(info.monthlyFee) || null;
        if (this.maxAmount != null) {
          this.paymentForm.get('amountPaid')?.setValidators([
            Validators.required,
            Validators.min(0.01),
            Validators.max(this.maxAmount)
          ]);
          this.paymentForm.get('amountPaid')?.updateValueAndValidity({ emitEvent: false });
          if (!this.paymentForm.get('amountPaid')!.dirty) {
            this.paymentForm.patchValue({ amountPaid: this.maxAmount }, { emitEvent: false });
          }
        }
      },
      error: (error) => {
        this.allocation = null;
        this.maxAmount = null;
        this.allocationLoadFailed = true;
        this.toast.error(error.error?.message || error.error || 'Could not load payment allocation');
      }
    });
  }

  formatMonthLabel(month: string): string {
    if (!month || !/^\d{4}-\d{2}$/.test(month)) {
      return month;
    }
    const [year, mon] = month.split('-').map(Number);
    return new Date(year, mon - 1, 1).toLocaleDateString(undefined, { month: 'long', year: 'numeric' });
  }

  onSubmit(): void {
    this.submitted = true;
    if (this.paymentForm.invalid || this.amountExceedsRemaining || this.allocationLoadFailed) {
      return;
    }

    this.loading = true;
    const payload = {
      studentId: Number(this.paymentForm.value.studentId),
      amountPaid: Number(this.paymentForm.value.amountPaid),
      paymentMethod: this.paymentForm.value.paymentMethod,
      notes: this.paymentForm.value.notes || null,
      paymentDate: toApiDate(new Date())!
    };

    this.feePaymentService.recordPayment(payload).subscribe({
      next: (payments) => {
        this.feePaymentService.downloadReceipts(payments).subscribe({
          next: () => this.router.navigate(['/fees']),
          error: () => this.router.navigate(['/fees'])
        });
      },
      error: (error) => {
        console.error('Error recording payment:', error);
        this.toast.error(error.error?.message || error.error || error.message || 'Error recording payment');
        this.loading = false;
      }
    });
  }
}
