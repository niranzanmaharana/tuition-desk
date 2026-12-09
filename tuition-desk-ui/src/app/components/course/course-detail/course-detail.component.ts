import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Batch } from '../../../models/batch.model';
import { Course } from '../../../models/course.model';
import { AuthService } from '../../../services/auth.service';
import { BatchService } from '../../../services/batch.service';
import { CourseService } from '../../../services/course.service';
import { ToastService } from '../../../services/toast.service';
import { EtDatePipe } from '../../../shared/date/et-date.pipe';
import { ScheduleViewComponent } from '../../../shared/schedule/schedule-view.component';

@Component({
  selector: 'app-course-detail',
  standalone: true,
  imports: [CommonModule, RouterLink, EtDatePipe, ScheduleViewComponent],
  templateUrl: './course-detail.component.html',
  styleUrl: './course-detail.component.css'
})
export class CourseDetailComponent implements OnInit {
  course: Course | null = null;
  batches: Batch[] = [];
  loading = false;

  constructor(
    private route: ActivatedRoute,
    private courseService: CourseService,
    private batchService: BatchService,
    public auth: AuthService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) {
      this.toast.error('Course not found');
      return;
    }
    this.loadCourse(id);
  }

  private loadCourse(id: number): void {
    this.loading = true;
    this.courseService.getCourseById(id).subscribe({
      next: (course) => {
        this.course = course;
        this.loading = false;
        this.loadBatches(id);
      },
      error: (error) => {
        console.error('Error loading course:', error);
        this.toast.error('Could not load course');
        this.loading = false;
      }
    });
  }

  private loadBatches(courseId: number): void {
    this.batchService.getAllBatches(courseId).subscribe({
      next: (batches) => (this.batches = batches),
      error: (error) => console.error('Error loading batches:', error)
    });
  }

  subjectNames(): string {
    if (!this.course?.subjects?.length) {
      return '—';
    }
    return this.course.subjects.map((s) => s.name).join(', ');
  }
}
