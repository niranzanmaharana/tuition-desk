import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AbstractControl, FormBuilder, FormGroup, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subject } from '../../../models/subject.model';
import { CourseService } from '../../../services/course.service';
import { ToastService } from '../../../services/toast.service';
import { SubjectMultiSelectComponent } from '../../../shared/subject-multi-select/subject-multi-select.component';

function atLeastOneSubject(control: AbstractControl): ValidationErrors | null {
  const value = control.value as Subject[] | null;
  return value && value.length > 0 ? null : { required: true };
}

@Component({
  selector: 'app-course-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, SubjectMultiSelectComponent],
  templateUrl: './course-form.component.html',
  styleUrl: './course-form.component.css'
})
export class CourseFormComponent implements OnInit {
  courseForm: FormGroup;
  submitted = false;
  loading = false;
  isEdit = false;
  courseId: number | null = null;

  constructor(
    private fb: FormBuilder,
    private courseService: CourseService,
    private router: Router,
    private route: ActivatedRoute,
    private toast: ToastService
  ) {
    this.courseForm = this.fb.group({
      name: ['', Validators.required],
      code: [{ value: '', disabled: true }],
      description: [''],
      classGrade: [''],
      subjects: [[] as Subject[], atLeastOneSubject],
      feeType: ['MONTHLY', Validators.required],
      feeAmount: [null, [Validators.required, Validators.min(0.01)]],
      durationMonths: [null],
      status: ['ACTIVE']
    });
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.isEdit = true;
      this.courseId = Number(idParam);
      this.loadCourse(this.courseId);
    }
  }

  loadCourse(id: number): void {
    this.loading = true;
    this.courseService.getCourseById(id).subscribe({
      next: (course) => {
        this.courseForm.patchValue({
          ...course,
          subjects: course.subjects || []
        });
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading course:', error);
        this.toast.error('Could not load course');
        this.loading = false;
      }
    });
  }

  onSubmit(): void {
    this.submitted = true;
    if (this.courseForm.invalid) {
      return;
    }

    const subjects = (this.courseForm.value.subjects || []) as Subject[];
    if (!subjects.length) {
      this.toast.error('Select or add at least one subject');
      return;
    }

    this.loading = true;
    const payload = {
      name: this.courseForm.value.name,
      description: this.courseForm.value.description || null,
      classGrade: this.courseForm.value.classGrade || null,
      feeType: this.courseForm.value.feeType,
      feeAmount: Number(this.courseForm.value.feeAmount),
      durationMonths: this.courseForm.value.durationMonths
        ? Number(this.courseForm.value.durationMonths)
        : null,
      status: this.courseForm.value.status,
      subjectIds: subjects.map((s) => s.id!).filter((id) => id != null)
    };

    const request$ = this.isEdit && this.courseId != null
      ? this.courseService.updateCourse(this.courseId, payload)
      : this.courseService.createCourse(payload);

    request$.subscribe({
      next: () => this.router.navigate(['/courses']),
      error: (error) => {
        console.error('Error saving course:', error);
        this.toast.error(error.error?.message || error.error || 'Error saving course');
        this.loading = false;
      }
    });
  }
}
