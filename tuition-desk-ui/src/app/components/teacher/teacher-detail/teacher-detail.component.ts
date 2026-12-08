import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { SalaryPayment } from '../../../models/salary-payment.model';
import { Teacher } from '../../../models/teacher.model';
import { AuthService } from '../../../services/auth.service';
import { SalaryPaymentService } from '../../../services/salary-payment.service';
import { TeacherService } from '../../../services/teacher.service';
import { ToastService } from '../../../services/toast.service';
import { EtDatePipe } from '../../../shared/date/et-date.pipe';

@Component({
  selector: 'app-teacher-detail',
  standalone: true,
  imports: [CommonModule, RouterLink, EtDatePipe],
  templateUrl: './teacher-detail.component.html',
  styleUrl: './teacher-detail.component.css'
})
export class TeacherDetailComponent implements OnInit {
  teacher: Teacher | null = null;
  salaries: SalaryPayment[] = [];
  loading = false;

  constructor(
    private route: ActivatedRoute,
    private teacherService: TeacherService,
    private salaryPaymentService: SalaryPaymentService,
    public auth: AuthService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.loadTeacher(+id);
      this.loadSalaries(+id);
    }
  }

  loadTeacher(id: number): void {
    this.loading = true;
    this.teacherService.getTeacherById(id).subscribe({
      next: (data) => {
        this.teacher = data;
        this.loading = false;
      },
      error: (error) => {
        this.toast.error(error.error?.message || 'Could not load teacher');
        this.loading = false;
      }
    });
  }

  loadSalaries(teacherId: number): void {
    this.salaryPaymentService.getPaymentsByTeacherId(teacherId).subscribe({
      next: (data) => {
        this.salaries = data;
      },
      error: (error) => {
        console.error('Error loading salaries:', error);
      }
    });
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

  deactivate(): void {
    if (!this.teacher?.id || this.teacher.status !== 'ACTIVE') {
      return;
    }
    if (!confirm('Are you sure you want to deactivate this teacher?')) {
      return;
    }
    this.teacherService.deleteTeacher(this.teacher.id).subscribe({
      next: () => this.loadTeacher(this.teacher!.id!),
      error: (error) => {
        this.toast.error(error.error?.message || 'Could not deactivate teacher');
      }
    });
  }
}
