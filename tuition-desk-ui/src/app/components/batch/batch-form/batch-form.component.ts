import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Course } from '../../../models/course.model';
import { BatchService } from '../../../services/batch.service';
import { CourseService } from '../../../services/course.service';
import { ToastService } from '../../../services/toast.service';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { ScheduleInputComponent } from '../../../shared/schedule/schedule-input.component';
import { isValidTime, parseSchedule } from '../../../shared/schedule/schedule-format';

@Component({
  selector: 'app-batch-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, DateInputComponent, ScheduleInputComponent],
  templateUrl: './batch-form.component.html',
  styleUrl: './batch-form.component.css'
})
export class BatchFormComponent implements OnInit {
  batchForm: FormGroup;
  courses: Course[] = [];
  submitted = false;
  loading = false;
  isEdit = false;
  batchId: number | null = null;

  constructor(
    private fb: FormBuilder,
    private batchService: BatchService,
    private courseService: CourseService,
    private router: Router,
    private route: ActivatedRoute,
    private toast: ToastService
  ) {
    this.batchForm = this.fb.group({
      courseId: ['', Validators.required],
      name: ['', Validators.required],
      code: [{ value: '', disabled: true }],
      schedule: [''],
      startDate: [''],
      endDate: [''],
      capacity: [null],
      status: ['ACTIVE']
    });
  }

  ngOnInit(): void {
    const presetCourseId = this.route.snapshot.queryParamMap.get('courseId');
    if (presetCourseId) {
      this.batchForm.patchValue({ courseId: Number(presetCourseId) });
    }

    this.courseService.getAllCourses().subscribe({
      next: (data) => {
        this.courses = data.filter((course) => course.status === 'ACTIVE' || this.isEdit);
        if (!this.courses.length) {
          this.toast.error('Create an active course before adding a batch.');
        }
      },
      error: (error) => console.error('Error loading courses:', error)
    });

    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.isEdit = true;
      this.batchId = Number(idParam);
      this.loadBatch(this.batchId);
    }
  }

  loadBatch(id: number): void {
    this.loading = true;
    this.batchService.getBatchById(id).subscribe({
      next: (batch) => {
        this.batchForm.patchValue({
          ...batch,
          courseId: batch.courseId
        });
        this.courses = this.courses.filter(
          (course) => course.status === 'ACTIVE' || course.id === batch.courseId
        );
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading batch:', error);
        this.toast.error('Could not load batch');
        this.loading = false;
      }
    });
  }

  onSubmit(): void {
    this.submitted = true;
    if (this.batchForm.invalid) {
      return;
    }

    const startDate = this.batchForm.value.startDate || null;
    const endDate = this.batchForm.value.endDate || null;
    if (startDate && endDate && endDate < startDate) {
      this.toast.error('End date cannot be before start date');
      return;
    }

    const scheduleRaw = this.batchForm.value.schedule || null;
    const schedule = parseSchedule(scheduleRaw);
    if ((schedule.startTime && !isValidTime(schedule.startTime)) || (schedule.endTime && !isValidTime(schedule.endTime))) {
      this.toast.error('Schedule times must use 24-hour HH:mm');
      return;
    }
    if (schedule.startTime && schedule.endTime && schedule.endTime <= schedule.startTime) {
      this.toast.error('Schedule end time must be after start time');
      return;
    }
    if ((schedule.startTime || schedule.endTime) && !schedule.days.length) {
      this.toast.error('Select at least one day for the schedule');
      return;
    }
    if (schedule.days.length && !schedule.startTime) {
      this.toast.error('Select a start time for the schedule');
      return;
    }

    this.loading = true;
    const payload = {
      ...this.batchForm.value,
      courseId: Number(this.batchForm.value.courseId),
      capacity: this.batchForm.value.capacity ? Number(this.batchForm.value.capacity) : null,
      startDate,
      endDate,
      schedule: scheduleRaw
    };

    const request$ = this.isEdit && this.batchId != null
      ? this.batchService.updateBatch(this.batchId, payload)
      : this.batchService.createBatch(payload);

    request$.subscribe({
      next: () => this.router.navigate(['/batches']),
      error: (error) => {
        console.error('Error saving batch:', error);
        this.toast.error(error.error?.message || error.error || 'Error saving batch');
        this.loading = false;
      }
    });
  }
}
