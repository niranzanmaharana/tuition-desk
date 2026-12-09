import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Batch } from '../../../models/batch.model';
import { Enrollment } from '../../../models/enrollment.model';
import { BatchService } from '../../../services/batch.service';
import { AuthService } from '../../../services/auth.service';
import { EnrollmentService } from '../../../services/enrollment.service';
import { ToastService } from '../../../services/toast.service';
import { EtDatePipe } from '../../../shared/date/et-date.pipe';
import { EtSchedulePipe } from '../../../shared/schedule/et-schedule.pipe';
import { ScheduleViewComponent } from '../../../shared/schedule/schedule-view.component';

@Component({
  selector: 'app-batch-detail',
  standalone: true,
  imports: [CommonModule, RouterLink, EtDatePipe, EtSchedulePipe, ScheduleViewComponent],
  templateUrl: './batch-detail.component.html',
  styleUrl: './batch-detail.component.css'
})
export class BatchDetailComponent implements OnInit {
  batch: Batch | null = null;
  enrollments: Enrollment[] = [];
  loading = false;

  constructor(
    private route: ActivatedRoute,
    private batchService: BatchService,
    private enrollmentService: EnrollmentService,
    public auth: AuthService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) {
      this.toast.error('Batch not found');
      return;
    }
    this.loadBatch(id);
  }

  private loadBatch(id: number): void {
    this.loading = true;
    this.batchService.getBatchById(id).subscribe({
      next: (batch) => {
        this.batch = batch;
        this.loading = false;
        this.loadEnrollments(id);
      },
      error: (error) => {
        console.error('Error loading batch:', error);
        this.toast.error('Could not load batch');
        this.loading = false;
      }
    });
  }

  private loadEnrollments(batchId: number): void {
    this.enrollmentService.getByBatch(batchId).subscribe({
      next: (rows) => (this.enrollments = rows.filter((e) => e.status === 'ACTIVE' || !e.status)),
      error: (error) => console.error('Error loading enrollments:', error)
    });
  }
}
