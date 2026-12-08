import { Component, ElementRef, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { StudentBulkUploadResponse } from '../../../models/student-bulk-upload.model';
import { StudentService } from '../../../services/student.service';

@Component({
  selector: 'app-student-bulk-upload',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './student-bulk-upload.component.html',
  styleUrl: './student-bulk-upload.component.css'
})
export class StudentBulkUploadComponent {
  @ViewChild('fileInput') fileInput?: ElementRef<HTMLInputElement>;

  selectedFile: File | null = null;
  uploading = false;
  downloadingTemplate = false;
  downloadingResults = false;
  dragOver = false;
  errorMessage = '';
  result: StudentBulkUploadResponse | null = null;

  constructor(private studentService: StudentService) {}

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.assignFile(input.files && input.files.length ? input.files[0] : null);
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.dragOver = true;
  }

  onDragLeave(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.dragOver = false;
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.dragOver = false;
    const file = event.dataTransfer?.files?.[0] ?? null;
    this.assignFile(file);
  }

  openFilePicker(): void {
    this.fileInput?.nativeElement.click();
  }

  clearFile(event?: Event): void {
    event?.stopPropagation();
    this.selectedFile = null;
    if (this.fileInput?.nativeElement) {
      this.fileInput.nativeElement.value = '';
    }
  }

  fileSizeLabel(): string {
    if (!this.selectedFile) {
      return '';
    }
    const bytes = this.selectedFile.size;
    if (bytes < 1024) {
      return `${bytes} B`;
    }
    if (bytes < 1024 * 1024) {
      return `${(bytes / 1024).toFixed(1)} KB`;
    }
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }

  downloadTemplate(): void {
    this.downloadingTemplate = true;
    this.errorMessage = '';
    this.studentService.downloadBulkTemplate().subscribe({
      next: (blob) => {
        this.saveBlob(blob, 'student-bulk-upload-template.xlsx');
        this.downloadingTemplate = false;
      },
      error: (error) => {
        console.error('Error downloading template:', error);
        this.errorMessage = 'Could not download template';
        this.downloadingTemplate = false;
      }
    });
  }

  upload(): void {
    if (!this.selectedFile) {
      this.errorMessage = 'Choose an Excel file to upload';
      return;
    }
    this.uploading = true;
    this.errorMessage = '';
    this.result = null;
    this.studentService.bulkUpload(this.selectedFile).subscribe({
      next: (response) => {
        this.result = response;
        this.uploading = false;
      },
      error: (error) => {
        console.error('Error uploading students:', error);
        this.errorMessage = error.error?.message || error.error || 'Upload failed';
        this.uploading = false;
      }
    });
  }

  downloadResults(): void {
    if (!this.result) {
      return;
    }
    this.downloadingResults = true;
    this.studentService.downloadBulkResults(this.result).subscribe({
      next: (blob) => {
        this.saveBlob(blob, 'student-bulk-upload-results.xlsx');
        this.downloadingResults = false;
      },
      error: (error) => {
        console.error('Error downloading results:', error);
        this.errorMessage = 'Could not download results Excel';
        this.downloadingResults = false;
      }
    });
  }

  private assignFile(file: File | null): void {
    this.errorMessage = '';
    if (!file) {
      this.selectedFile = null;
      return;
    }
    const name = file.name.toLowerCase();
    if (!name.endsWith('.xlsx') && !name.endsWith('.xls')) {
      this.errorMessage = 'Please choose an Excel file (.xlsx)';
      this.selectedFile = null;
      return;
    }
    this.selectedFile = file;
  }

  private saveBlob(blob: Blob, filename: string): void {
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = filename;
    anchor.click();
    URL.revokeObjectURL(url);
  }
}
