import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { switchMap, of } from 'rxjs';
import { Student } from '../../../models/student.model';
import { AuthService } from '../../../services/auth.service';
import { StudentService } from '../../../services/student.service';
import { ToastService } from '../../../services/toast.service';
import { DateInputComponent } from '../../../shared/date-input/date-input.component';
import { StudentAvatarComponent } from '../../../shared/student-avatar/student-avatar.component';

@Component({
  selector: 'app-student-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    DateInputComponent,
    StudentAvatarComponent
  ],
  templateUrl: './student-form.component.html',
  styleUrl: './student-form.component.css'
})
export class StudentFormComponent implements OnInit {
  studentForm: FormGroup;
  submitted = false;
  loading = false;
  uploadingPhoto = false;
  isEdit = false;
  studentId: number | null = null;
  registrationNumber: string | null = null;
  photoUrl: string | null = null;
  pendingPhoto: File | null = null;
  previewObjectUrl: string | null = null;
  readonly maxDateOfBirth = new Date();

  constructor(
    private fb: FormBuilder,
    private studentService: StudentService,
    private router: Router,
    private route: ActivatedRoute,
    public auth: AuthService,
    private toast: ToastService
  ) {
    this.studentForm = this.fb.group({
      fullName: ['', Validators.required],
      dateOfBirth: [''],
      gender: [''],
      parentName: [''],
      contactNumber: [''],
      email: ['', Validators.email],
      address: [''],
      classGrade: [''],
      status: ['ACTIVE']
    });
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.isEdit = true;
      this.studentId = Number(idParam);
      this.loadStudent(this.studentId);
    }
  }

  get displayPhotoUrl(): string | null {
    return this.previewObjectUrl || this.photoUrl;
  }

  get previewName(): string {
    return this.studentForm.get('fullName')?.value || '';
  }

  loadStudent(id: number): void {
    this.loading = true;
    this.studentService.getStudentById(id).subscribe({
      next: (student) => {
        this.studentForm.patchValue({
          fullName: student.fullName,
          dateOfBirth: student.dateOfBirth || '',
          gender: student.gender || '',
          parentName: student.parentName || '',
          contactNumber: student.contactNumber || '',
          email: student.email || '',
          address: student.address || '',
          classGrade: student.classGrade || '',
          status: student.status || 'ACTIVE'
        });
        this.registrationNumber = student.registrationNumber || null;
        this.photoUrl = student.photoUrl || null;
        this.loading = false;
      },
      error: (error) => {
        this.toast.error(error.error?.message || 'Could not load student');
        this.loading = false;
      }
    });
  }

  onPhotoSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file || !this.auth.canWriteFeature(this.auth.features.FEATURE_STUDENT_PHOTO)) {
      return;
    }
    if (file.size > 2 * 1024 * 1024) {
      this.toast.error('Photo must be 2 MB or smaller');
      return;
    }
    if (!/^image\/(png|jpeg|jpg|webp|gif)$/i.test(file.type)) {
      this.toast.error('Photo must be a PNG, JPEG, WEBP, or GIF image');
      return;
    }

    this.clearPreviewUrl();
    this.pendingPhoto = file;
    this.previewObjectUrl = URL.createObjectURL(file);

    if (this.isEdit && this.studentId != null) {
      this.uploadingPhoto = true;
      this.studentService.uploadPhoto(this.studentId, file).subscribe({
        next: (student) => {
          this.uploadingPhoto = false;
          this.pendingPhoto = null;
          this.clearPreviewUrl();
          this.photoUrl = student.photoUrl || null;
        },
        error: (error) => {
          this.uploadingPhoto = false;
          this.toast.error(error.error?.message || 'Could not upload photo');
        }
      });
    }
  }

  removePhoto(): void {
    this.pendingPhoto = null;
    this.clearPreviewUrl();

    if (!this.isEdit || this.studentId == null || !this.photoUrl) {
      this.photoUrl = null;
      return;
    }
    if (!this.auth.canWriteFeature(this.auth.features.FEATURE_STUDENT_PHOTO)) {
      return;
    }

    this.uploadingPhoto = true;
    this.studentService.clearPhoto(this.studentId).subscribe({
      next: (student) => {
        this.uploadingPhoto = false;
        this.photoUrl = student.photoUrl || null;
      },
      error: (error) => {
        this.uploadingPhoto = false;
        this.toast.error(error.error?.message || 'Could not remove photo');
      }
    });
  }

  onSubmit(): void {
    this.submitted = true;
    if (this.studentForm.invalid) {
      return;
    }

    this.loading = true;
    const payload = {
      ...this.studentForm.value,
      dateOfBirth: this.studentForm.value.dateOfBirth || null,
      email: this.studentForm.value.email || null
    };

    const request$ =
      this.isEdit && this.studentId != null
        ? this.studentService.updateStudent(this.studentId, payload)
        : this.studentService.registerStudent(payload);

    request$
      .pipe(
        switchMap((student: Student) => {
          if (this.pendingPhoto && student.id != null) {
            return this.studentService.uploadPhoto(student.id, this.pendingPhoto);
          }
          return of(student);
        })
      )
      .subscribe({
        next: () => this.router.navigate(['/students']),
        error: (error) => {
          this.toast.error(error.error?.message || error.error || 'Error saving student');
          this.loading = false;
        }
      });
  }

  private clearPreviewUrl(): void {
    if (this.previewObjectUrl) {
      URL.revokeObjectURL(this.previewObjectUrl);
      this.previewObjectUrl = null;
    }
  }
}
