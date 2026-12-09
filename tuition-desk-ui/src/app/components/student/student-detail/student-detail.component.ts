import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { StudentService } from '../../../services/student.service';
import { FeePaymentService } from '../../../services/fee-payment.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { Student } from '../../../models/student.model';
import { FeePayment } from '../../../models/fee-payment.model';
import { EtDatePipe } from '../../../shared/date/et-date.pipe';
import { StudentAvatarComponent } from '../../../shared/student-avatar/student-avatar.component';

@Component({
  selector: 'app-student-detail',
  standalone: true,
  imports: [CommonModule, RouterLink, EtDatePipe, StudentAvatarComponent],
  templateUrl: './student-detail.component.html',
  styleUrl: './student-detail.component.css'
})
export class StudentDetailComponent implements OnInit {
  student: Student | null = null;
  payments: FeePayment[] = [];
  loading = false;
  downloadingReceiptId: number | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private studentService: StudentService,
    private feePaymentService: FeePaymentService,
    public auth: AuthService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.loadStudent(+id);
      this.loadPayments(+id);
    }
  }

  downloadReceipt(payment: FeePayment): void {
    if (payment.id == null || this.downloadingReceiptId != null) {
      return;
    }
    this.downloadingReceiptId = payment.id;
    this.feePaymentService.downloadReceipt(payment).subscribe({
      next: () => {
        this.downloadingReceiptId = null;
      },
      error: (error) => {
        console.error('Error downloading receipt:', error);
        this.downloadingReceiptId = null;
        this.toast.error(error.error?.message || 'Could not download receipt');
      }
    });
  }

  loadStudent(id: number): void {
    this.loading = true;
    this.studentService.getStudentById(id).subscribe({
      next: (data) => {
        this.student = data;
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading student:', error);
        this.loading = false;
      }
    });
  }

  loadPayments(studentId: number): void {
    this.feePaymentService.getPaymentsByStudentId(studentId).subscribe({
      next: (data) => {
        this.payments = data;
      },
      error: (error) => {
        console.error('Error loading payments:', error);
      }
    });
  }
}
