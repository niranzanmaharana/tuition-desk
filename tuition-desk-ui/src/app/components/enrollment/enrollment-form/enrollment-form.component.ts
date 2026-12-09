import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../../../services/auth.service';
import { EnrollmentService } from '../../../services/enrollment.service';
import { StudentService } from '../../../services/student.service';
import { CourseService } from '../../../services/course.service';
import { BatchService } from '../../../services/batch.service';
import { ToastService } from '../../../services/toast.service';
import { Student } from '../../../models/student.model';
import { Course } from '../../../models/course.model';
import { Batch } from '../../../models/batch.model';
import { toApiDate } from '../../../shared/date/date-format';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { EtSchedulePipe } from '../../../shared/schedule/et-schedule.pipe';

@Component({
  selector: 'app-enrollment-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, DateInputComponent, EtSchedulePipe],
  templateUrl: './enrollment-form.component.html',
  styleUrl: './enrollment-form.component.css'
})
export class EnrollmentFormComponent implements OnInit, OnDestroy {
  enrollmentForm: FormGroup;
  students: Student[] = [];
  courses: Course[] = [];
  batches: Batch[] = [];
  submitted = false;
  loading = false;
  readonly maxEnrolledDate = new Date();
  private courseSub?: Subscription;
  private presetStudentId: number | null = null;

  constructor(
    private fb: FormBuilder,
    private enrollmentService: EnrollmentService,
    private studentService: StudentService,
    private courseService: CourseService,
    private batchService: BatchService,
    private router: Router,
    private route: ActivatedRoute,
    public auth: AuthService,
    private toast: ToastService
  ) {
    this.enrollmentForm = this.fb.group({
      studentId: ['', Validators.required],
      courseId: ['', Validators.required],
      batchId: ['', Validators.required],
      enrolledDate: [toApiDate(new Date()), Validators.required]
    });
  }

  ngOnInit(): void {
    const studentParam = this.route.snapshot.queryParamMap.get('studentId');
    if (studentParam) {
      this.presetStudentId = Number(studentParam);
    }

    this.loadStudents();
    this.loadCourses();

    this.enrollmentForm.get('batchId')!.disable({ emitEvent: false });
    this.courseSub = this.enrollmentForm.get('courseId')!.valueChanges.subscribe((courseId) => {
      const batchControl = this.enrollmentForm.get('batchId')!;
      batchControl.reset('', { emitEvent: false });
      this.batches = [];
      if (courseId) {
        batchControl.enable({ emitEvent: false });
        this.loadBatches(Number(courseId));
      } else {
        batchControl.disable({ emitEvent: false });
      }
    });
  }

  ngOnDestroy(): void {
    this.courseSub?.unsubscribe();
  }

  loadStudents(): void {
    this.studentService.getUnenrolledStudents().subscribe({
      next: (data) => {
        this.students = data;
        if (this.presetStudentId) {
          const exists = data.some((s) => s.id === this.presetStudentId);
          if (exists) {
            this.enrollmentForm.patchValue({ studentId: this.presetStudentId });
          } else {
            // Already enrolled or inactive — still load that student for display context
            this.studentService.getStudentById(this.presetStudentId).subscribe({
              next: (student) => {
                if (student.enrolled) {
                  this.toast.error(`${student.fullName} is already enrolled.`);
                } else {
                  this.students = [student, ...this.students];
                  this.enrollmentForm.patchValue({ studentId: student.id });
                }
              }
            });
          }
        }
      },
      error: (error) => {
        console.error('Error loading students:', error);
        this.toast.error('Could not load students awaiting enrollment');
      }
    });
  }

  loadCourses(): void {
    this.courseService.getActiveCourses().subscribe({
      next: (data) => {
        this.courses = data;
      },
      error: (error) => {
        console.error('Error loading courses:', error);
      }
    });
  }

  loadBatches(courseId: number): void {
    this.batchService.getAllBatches(courseId).subscribe({
      next: (data) => {
        this.batches = data.filter((b) => b.status !== 'INACTIVE');
      },
      error: (error) => {
        console.error('Error loading batches:', error);
        this.batches = [];
      }
    });
  }

  selectedCourseFeeLabel(): string {
    const courseId = Number(this.enrollmentForm.get('courseId')!.value);
    const course = this.courses.find((c) => c.id === courseId);
    if (!course || course.feeAmount == null) {
      return '';
    }
    const period = course.feeType === 'YEARLY' ? 'year' : 'month';
    return `${course.feeAmount.toFixed(2)} / ${period}`;
  }

  onSubmit(): void {
    this.submitted = true;
    if (this.enrollmentForm.invalid) {
      return;
    }

    this.loading = true;
    const raw = this.enrollmentForm.getRawValue();
    const payload = {
      studentId: Number(raw.studentId),
      courseId: Number(raw.courseId),
      batchId: Number(raw.batchId),
      enrolledDate: raw.enrolledDate
    };

    this.enrollmentService.enroll(payload).subscribe({
      next: () => this.router.navigate(['/students']),
      error: (error) => {
        console.error('Error enrolling student:', error);
        this.toast.error(error.error?.message || error.error || 'Error enrolling student');
        this.loading = false;
      }
    });
  }
}
