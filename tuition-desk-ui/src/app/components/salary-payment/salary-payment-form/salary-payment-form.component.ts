import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subscription, debounceTime, distinctUntilChanged } from 'rxjs';
import { SalaryAllocationInfo } from '../../../models/salary-allocation.model';
import { Teacher } from '../../../models/teacher.model';
import { SalaryPaymentService } from '../../../services/salary-payment.service';
import { TeacherService } from '../../../services/teacher.service';
import { ToastService } from '../../../services/toast.service';
import { toApiDate } from '../../../shared/date/date-format';

@Component({
  selector: 'app-salary-payment-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './salary-payment-form.component.html',
  styleUrl: './salary-payment-form.component.css'
})
export class SalaryPaymentFormComponent implements OnInit, OnDestroy {
  paymentForm: FormGroup;
  teachers: Teacher[] = [];
  allocation: SalaryAllocationInfo | null = null;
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
    private salaryPaymentService: SalaryPaymentService,
    private teacherService: TeacherService,
    private router: Router,
    private route: ActivatedRoute,
    private toast: ToastService
  ) {
    this.paymentForm = this.fb.group({
      teacherId: ['', Validators.required],
      amountPaid: [null, [Validators.required, Validators.min(0.01)]],
      paymentMethod: ['CASH', Validators.required],
      referenceNumber: [''],
      notes: ['']
    });
  }

  ngOnInit(): void {
    this.loadTeachers();
    this.subs.add(
      this.paymentForm.get('teacherId')!.valueChanges.subscribe(() => this.refreshAllocation(true))
    );
    this.subs.add(
      this.paymentForm.get('amountPaid')!.valueChanges.pipe(
        debounceTime(250),
        distinctUntilChanged()
      ).subscribe(() => this.refreshAllocation(false))
    );

    const preselectId = this.route.snapshot.queryParamMap.get('teacherId');
    if (preselectId) {
      this.paymentForm.patchValue({ teacherId: preselectId });
    }
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
  }

  loadTeachers(): void {
    this.teacherService.getActiveTeachers().subscribe({
      next: (data) => {
        this.teachers = data;
        const teacherId = Number(this.paymentForm.get('teacherId')!.value);
        if (teacherId) {
          this.refreshAllocation(true);
        }
      },
      error: (error) => {
        console.error('Error loading teachers:', error);
        this.toast.error(error.error?.message || 'Could not load teachers');
      }
    });
  }

  refreshAllocation(seedAmount: boolean): void {
    const teacherId = Number(this.paymentForm.get('teacherId')!.value);
    if (!teacherId) {
      this.allocation = null;
      this.allocationLoadFailed = false;
      this.maxAmount = null;
      return;
    }

    const rawAmount = this.paymentForm.get('amountPaid')!.value;
    const amount = rawAmount !== '' && rawAmount != null ? Number(rawAmount) : null;

    this.salaryPaymentService.getAllocationInfo(teacherId, amount && amount > 0 ? amount : null).subscribe({
      next: (info) => {
        this.allocation = info;
        this.allocationLoadFailed = false;
        const remaining = Number(info.openMonthRemaining);
        this.maxAmount = Number.isFinite(remaining) && remaining > 0 ? remaining : Number(info.monthlySalary) || null;
        if (this.maxAmount != null) {
          this.paymentForm.get('amountPaid')?.setValidators([
            Validators.required,
            Validators.min(0.01),
            Validators.max(this.maxAmount)
          ]);
          this.paymentForm.get('amountPaid')?.updateValueAndValidity({ emitEvent: false });
          if (seedAmount && !this.paymentForm.get('amountPaid')!.dirty) {
            this.paymentForm.patchValue({ amountPaid: this.maxAmount }, { emitEvent: false });
          }
        }
      },
      error: (error) => {
        this.allocation = null;
        this.maxAmount = null;
        this.allocationLoadFailed = true;
        this.toast.error(error.error?.message || error.error || 'Could not load salary allocation');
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
    if (this.paymentForm.invalid || this.allocationLoadFailed || this.amountExceedsRemaining) {
      return;
    }

    this.loading = true;
    const raw = this.paymentForm.getRawValue();
    const payload = {
      teacherId: Number(raw.teacherId),
      amountPaid: Number(raw.amountPaid),
      paymentMethod: raw.paymentMethod,
      referenceNumber: raw.referenceNumber || null,
      notes: raw.notes || null,
      paymentDate: toApiDate(new Date())!
    };

    this.salaryPaymentService.recordPayment(payload).subscribe({
      next: () => this.router.navigate(['/salaries']),
      error: (error) => {
        this.toast.error(error.error?.message || error.error || 'Could not record salary');
        this.loading = false;
      }
    });
  }
}
