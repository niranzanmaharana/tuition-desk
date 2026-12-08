import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TeacherService } from '../../../services/teacher.service';
import { ToastService } from '../../../services/toast.service';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';

@Component({
  selector: 'app-teacher-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, DateInputComponent],
  templateUrl: './teacher-form.component.html',
  styleUrl: './teacher-form.component.css'
})
export class TeacherFormComponent implements OnInit {
  teacherForm: FormGroup;
  submitted = false;
  loading = false;
  isEdit = false;
  teacherId: number | null = null;

  constructor(
    private fb: FormBuilder,
    private teacherService: TeacherService,
    private router: Router,
    private route: ActivatedRoute,
    private toast: ToastService
  ) {
    this.teacherForm = this.fb.group({
      fullName: ['', Validators.required],
      contactNumber: [''],
      email: ['', Validators.email],
      address: [''],
      joinDate: [''],
      monthlySalary: [null, [Validators.required, Validators.min(0)]],
      status: ['ACTIVE']
    });
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.isEdit = true;
      this.teacherId = Number(idParam);
      this.loadTeacher(this.teacherId);
    }
  }

  loadTeacher(id: number): void {
    this.loading = true;
    this.teacherService.getTeacherById(id).subscribe({
      next: (teacher) => {
        this.teacherForm.patchValue({
          fullName: teacher.fullName,
          contactNumber: teacher.contactNumber || '',
          email: teacher.email || '',
          address: teacher.address || '',
          joinDate: teacher.joinDate || '',
          monthlySalary: teacher.monthlySalary,
          status: teacher.status || 'ACTIVE'
        });
        this.loading = false;
      },
      error: (error) => {
        this.toast.error(error.error?.message || 'Could not load teacher');
        this.loading = false;
      }
    });
  }

  onSubmit(): void {
    this.submitted = true;
    if (this.teacherForm.invalid) {
      return;
    }

    this.loading = true;
    const raw = this.teacherForm.getRawValue();
    const payload = {
      fullName: String(raw.fullName || '').trim(),
      contactNumber: raw.contactNumber || null,
      email: raw.email || null,
      address: raw.address || null,
      joinDate: raw.joinDate || null,
      monthlySalary: Number(raw.monthlySalary),
      status: raw.status || 'ACTIVE'
    };

    const request$ =
      this.isEdit && this.teacherId != null
        ? this.teacherService.updateTeacher(this.teacherId, payload)
        : this.teacherService.createTeacher(payload);

    request$.subscribe({
      next: () => this.router.navigate(['/teachers']),
      error: (error) => {
        this.toast.error(error.error?.message || error.error || 'Error saving teacher');
        this.loading = false;
      }
    });
  }
}
