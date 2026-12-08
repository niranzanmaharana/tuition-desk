import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subscription, forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { EnrollmentService } from '../../../services/enrollment.service';
import { StudentService } from '../../../services/student.service';
import { CourseService } from '../../../services/course.service';
import { BatchService } from '../../../services/batch.service';
import { ToastService } from '../../../services/toast.service';
import { Student } from '../../../models/student.model';
import { Course } from '../../../models/course.model';
import { Batch } from '../../../models/batch.model';
import { BulkEnrollmentResult } from '../../../models/enrollment.model';
import { toApiDate } from '../../../shared/date/date-format';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { EtSchedulePipe } from '../../../shared/schedule/et-schedule.pipe';

type TransferPane = 'available' | 'batch';

@Component({
  selector: 'app-bulk-enrollment',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, DateInputComponent, EtSchedulePipe],
  templateUrl: './bulk-enrollment.component.html',
  styleUrl: './bulk-enrollment.component.css'
})
export class BulkEnrollmentComponent implements OnInit, OnDestroy {
  /** From batch detail: course/batch locked, pick students. */
  batchMode = false;
  lockedBatch: Batch | null = null;

  selectedStudents: Student[] = [];
  unenrolledPool: Student[] = [];
  selectedIds = new Set<number>();
  highlightedAvailable = new Set<number>();
  highlightedBatch = new Set<number>();
  dragOverPane: TransferPane | null = null;

  courses: Course[] = [];
  batches: Batch[] = [];

  form: FormGroup;
  submitted = false;
  loading = false;
  bootstrapping = true;
  result: BulkEnrollmentResult | null = null;

  readonly maxEnrolledDate = new Date();
  private courseSub?: Subscription;
  private dragStudentId: number | null = null;

  constructor(
    private fb: FormBuilder,
    private route: ActivatedRoute,
    private router: Router,
    private enrollmentService: EnrollmentService,
    private studentService: StudentService,
    private courseService: CourseService,
    private batchService: BatchService,
    private toast: ToastService
  ) {
    this.form = this.fb.group({
      courseId: ['', Validators.required],
      batchId: ['', Validators.required],
      enrolledDate: [toApiDate(new Date()), Validators.required]
    });
  }

  ngOnInit(): void {
    const batchIdParam = this.route.snapshot.queryParamMap.get('batchId');
    const stateIds = (history.state?.['studentIds'] as number[] | undefined) ?? [];

    if (batchIdParam) {
      this.batchMode = true;
      this.bootstrapBatchMode(Number(batchIdParam));
    } else if (stateIds.length) {
      this.batchMode = false;
      this.bootstrapStudentMode(stateIds.map(Number).filter((id) => !!id));
    } else {
      this.bootstrapping = false;
      this.toast.error('No students selected. Go back to the student list or a batch to enroll.');
    }
  }

  ngOnDestroy(): void {
    this.courseSub?.unsubscribe();
  }

  get backLink(): string[] {
    if (this.batchMode && this.lockedBatch?.id) {
      return ['/batches', String(this.lockedBatch.id)];
    }
    return ['/students'];
  }

  get backLabel(): string {
    return this.batchMode ? 'Back to batch' : 'Back to students';
  }

  availableStudents(): Student[] {
    return this.unenrolledPool.filter((s) => s.id != null && !this.selectedIds.has(s.id));
  }

  isHighlighted(pane: TransferPane, id: number | undefined): boolean {
    if (id == null) {
      return false;
    }
    return pane === 'available' ? this.highlightedAvailable.has(id) : this.highlightedBatch.has(id);
  }

  toggleHighlight(pane: TransferPane, student: Student, event?: MouseEvent): void {
    if (!student.id) {
      return;
    }
    const current = pane === 'available' ? this.highlightedAvailable : this.highlightedBatch;
    const next = new Set(current);
    if (event?.ctrlKey || event?.metaKey) {
      if (next.has(student.id)) {
        next.delete(student.id);
      } else {
        next.add(student.id);
      }
    } else {
      const alreadyOnly = next.size === 1 && next.has(student.id);
      next.clear();
      if (!alreadyOnly) {
        next.add(student.id);
      }
    }
    if (pane === 'available') {
      this.highlightedAvailable = next;
    } else {
      this.highlightedBatch = next;
    }
  }

  moveHighlightedToBatch(): void {
    const ids = [...this.highlightedAvailable];
    this.addToBatch(ids);
    this.highlightedAvailable = new Set();
  }

  moveHighlightedToAvailable(): void {
    const ids = [...this.highlightedBatch];
    this.removeFromBatch(ids);
    this.highlightedBatch = new Set();
  }

  moveAllToBatch(): void {
    this.addToBatch(this.availableStudents().map((s) => s.id!));
    this.highlightedAvailable = new Set();
  }

  moveAllToAvailable(): void {
    this.removeFromBatch([...this.selectedIds]);
    this.highlightedBatch = new Set();
  }

  removeSelected(studentId: number): void {
    this.removeFromBatch([studentId]);
    this.highlightedBatch.delete(studentId);
  }

  onDragStart(pane: TransferPane, student: Student, event: DragEvent): void {
    if (!student.id) {
      return;
    }
    this.dragStudentId = student.id;
    const set = pane === 'available' ? this.highlightedAvailable : this.highlightedBatch;
    if (!set.has(student.id)) {
      set.clear();
      set.add(student.id);
    }
    event.dataTransfer?.setData('text/plain', String(student.id));
    event.dataTransfer?.setData('application/x-pane', pane);
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'move';
    }
  }

  onDragOver(pane: TransferPane, event: DragEvent): void {
    event.preventDefault();
    this.dragOverPane = pane;
    if (event.dataTransfer) {
      event.dataTransfer.dropEffect = 'move';
    }
  }

  onDragLeave(pane: TransferPane): void {
    if (this.dragOverPane === pane) {
      this.dragOverPane = null;
    }
  }

  onDrop(targetPane: TransferPane, event: DragEvent): void {
    event.preventDefault();
    this.dragOverPane = null;
    const sourcePane = (event.dataTransfer?.getData('application/x-pane') || '') as TransferPane;
    const id = Number(event.dataTransfer?.getData('text/plain') || this.dragStudentId || 0);
    this.dragStudentId = null;
    if (!id || sourcePane === targetPane) {
      return;
    }

    if (targetPane === 'batch') {
      const ids =
        sourcePane === 'available' && this.highlightedAvailable.has(id)
          ? [...this.highlightedAvailable]
          : [id];
      this.addToBatch(ids);
      this.highlightedAvailable = new Set();
    } else {
      const ids =
        sourcePane === 'batch' && this.highlightedBatch.has(id)
          ? [...this.highlightedBatch]
          : [id];
      this.removeFromBatch(ids);
      this.highlightedBatch = new Set();
    }
  }

  selectedCourseFeeLabel(): string {
    const courseId = Number(this.form.get('courseId')!.value);
    const course = this.courses.find((c) => c.id === courseId);
    if (!course || course.feeAmount == null) {
      return '';
    }
    const period = course.feeType === 'YEARLY' ? 'year' : 'month';
    return `${course.feeAmount.toFixed(2)} / ${period}`;
  }

  onSubmit(): void {
    this.submitted = true;
    this.result = null;

    if (this.selectedStudents.length === 0) {
      this.toast.error('Move at least one student into the batch list to enroll.');
      return;
    }
    if (this.form.invalid) {
      return;
    }

    this.loading = true;
    const raw = this.form.getRawValue();
    this.enrollmentService
      .bulkEnroll({
        studentIds: this.selectedStudents.map((s) => s.id!),
        courseId: Number(raw.courseId),
        batchId: Number(raw.batchId),
        enrolledDate: raw.enrolledDate
      })
      .subscribe({
        next: (result) => {
          this.result = result;
          this.loading = false;
          const enrolledIds = new Set(result.enrolled.map((e) => e.studentId));
          this.selectedStudents = this.selectedStudents.filter((s) => !enrolledIds.has(s.id!));
          this.selectedIds = new Set(this.selectedStudents.map((s) => s.id!));
          this.highlightedBatch = new Set();
          if (this.batchMode) {
            this.unenrolledPool = this.unenrolledPool.filter((s) => !enrolledIds.has(s.id!));
          }
          if (result.failures.length) {
            this.toast.error(
              `${result.enrolled.length} enrolled, ${result.failures.length} could not be enrolled`
            );
          } else {
            this.toast.success(`${result.enrolled.length} student(s) enrolled`);
          }
        },
        error: (error) => {
          console.error('Bulk enroll failed:', error);
          this.toast.error(error.error?.message || error.error || 'Could not enroll students');
          this.loading = false;
        }
      });
  }

  private addToBatch(ids: number[]): void {
    const byId = new Map(this.unenrolledPool.map((s) => [s.id!, s]));
    // Also allow students already resolved into selectedStudents (student mode)
    for (const s of this.selectedStudents) {
      if (s.id != null) {
        byId.set(s.id, s);
      }
    }
    for (const id of ids) {
      if (this.selectedIds.has(id)) {
        continue;
      }
      const student = byId.get(id);
      if (!student) {
        continue;
      }
      this.selectedIds.add(id);
      this.selectedStudents = [...this.selectedStudents, student];
    }
  }

  private removeFromBatch(ids: number[]): void {
    const remove = new Set(ids);
    this.selectedStudents = this.selectedStudents.filter((s) => s.id == null || !remove.has(s.id));
    for (const id of ids) {
      this.selectedIds.delete(id);
    }
  }

  private bootstrapStudentMode(studentIds: number[]): void {
    forkJoin({
      courses: this.courseService.getActiveCourses().pipe(catchError(() => of([] as Course[]))),
      unenrolled: this.studentService.getUnenrolledStudents().pipe(catchError(() => of([] as Student[])))
    }).subscribe({
      next: ({ courses, unenrolled }) => {
        this.courses = courses ?? [];
        this.wireCourseBatch();

        const byId = new Map((unenrolled ?? []).map((s) => [s.id!, s]));
        const missing = studentIds.filter((id) => !byId.has(id));
        const found = studentIds.map((id) => byId.get(id)).filter((s): s is Student => !!s);

        if (!missing.length) {
          this.applySelectedStudents(studentIds, found);
          return;
        }

        forkJoin(
          missing.map((id) =>
            this.studentService.getStudentById(id).pipe(catchError(() => of(null)))
          )
        ).subscribe({
          next: (extras) => {
            const resolved = [...found];
            for (const student of extras) {
              if (student && !student.enrolled && student.status === 'ACTIVE') {
                resolved.push(student);
              }
            }
            this.applySelectedStudents(studentIds, resolved);
          },
          error: () => this.applySelectedStudents(studentIds, found)
        });
      },
      error: () => {
        this.toast.error('Could not load enrollment data');
        this.bootstrapping = false;
      }
    });
  }

  private applySelectedStudents(orderIds: number[], resolved: Student[]): void {
    const map = new Map(resolved.map((s) => [s.id!, s]));
    this.selectedStudents = orderIds.map((id) => map.get(id)).filter((s): s is Student => !!s);
    this.selectedIds = new Set(this.selectedStudents.map((s) => s.id!));
    if (!this.selectedStudents.length) {
      this.toast.error('None of the selected students are available for enrollment.');
    }
    this.bootstrapping = false;
  }

  private bootstrapBatchMode(batchId: number): void {
    if (!batchId) {
      this.toast.error('Batch not found');
      this.bootstrapping = false;
      return;
    }

    forkJoin({
      batch: this.batchService.getBatchById(batchId),
      unenrolled: this.studentService.getUnenrolledStudents()
    }).subscribe({
      next: ({ batch, unenrolled }) => {
        this.lockedBatch = batch;
        this.unenrolledPool = (unenrolled ?? []).filter((s) => s.status === 'ACTIVE');
        this.form.patchValue({
          courseId: batch.courseId,
          batchId: batch.id
        });
        this.form.get('courseId')!.disable({ emitEvent: false });
        this.form.get('batchId')!.disable({ emitEvent: false });
        this.bootstrapping = false;
      },
      error: (error) => {
        console.error(error);
        this.toast.error('Could not load batch or students');
        this.bootstrapping = false;
      }
    });
  }

  private wireCourseBatch(): void {
    this.form.get('batchId')!.disable({ emitEvent: false });
    this.courseSub = this.form.get('courseId')!.valueChanges.subscribe((courseId) => {
      const batchControl = this.form.get('batchId')!;
      batchControl.reset('', { emitEvent: false });
      this.batches = [];
      if (courseId) {
        batchControl.enable({ emitEvent: false });
        this.batchService.getAllBatches(Number(courseId)).subscribe({
          next: (data) => {
            this.batches = (data ?? []).filter((b) => b.status !== 'INACTIVE');
          },
          error: () => {
            this.batches = [];
          }
        });
      } else {
        batchControl.disable({ emitEvent: false });
      }
    });
  }
}
