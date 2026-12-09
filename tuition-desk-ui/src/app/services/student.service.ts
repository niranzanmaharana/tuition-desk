import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { LIST_PAGE_SIZE, PageResponse } from '../models/page.model';
import { StudentBulkUploadResponse } from '../models/student-bulk-upload.model';
import { Student } from '../models/student.model';

export interface StudentSearchParams {
  page?: number;
  size?: number;
  name?: string | null;
  rollNumber?: number | null;
  joinedFrom?: string | null;
  joinedTo?: string | null;
  enrollmentStatus?: string | null;
  includeInactive?: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class StudentService {
  private apiUrl = `${API_ORIGIN}/api/students`;

  constructor(private http: HttpClient) { }

  registerStudent(student: Student): Observable<Student> {
    return this.http.post<Student>(this.apiUrl, student);
  }

  searchStudents(params: StudentSearchParams = {}): Observable<PageResponse<Student>> {
    let httpParams = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? LIST_PAGE_SIZE))
      .set('includeInactive', String(!!params.includeInactive));

    if (params.name?.trim()) {
      httpParams = httpParams.set('name', params.name.trim());
    }
    if (params.rollNumber != null && !Number.isNaN(params.rollNumber)) {
      httpParams = httpParams.set('rollNumber', String(params.rollNumber));
    }
    if (params.joinedFrom) {
      httpParams = httpParams.set('joinedFrom', params.joinedFrom);
    }
    if (params.joinedTo) {
      httpParams = httpParams.set('joinedTo', params.joinedTo);
    }
    if (params.enrollmentStatus && params.enrollmentStatus !== 'ALL') {
      httpParams = httpParams.set('enrollmentStatus', params.enrollmentStatus);
    }

    return this.http.get<PageResponse<Student>>(this.apiUrl, { params: httpParams });
  }

  getAllStudents(): Observable<Student[]> {
    return this.http.get<Student[]>(this.apiUrl);
  }

  getStudentById(id: number): Observable<Student> {
    return this.http.get<Student>(`${this.apiUrl}/${id}`);
  }

  getActiveStudents(): Observable<Student[]> {
    return this.http.get<Student[]>(`${this.apiUrl}/active`);
  }

  getUnenrolledStudents(): Observable<Student[]> {
    return this.http.get<Student[]>(`${this.apiUrl}/unenrolled`);
  }

  updateStudent(id: number, student: Student): Observable<Student> {
    return this.http.put<Student>(`${this.apiUrl}/${id}`, student);
  }

  uploadPhoto(id: number, file: File): Observable<Student> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<Student>(`${this.apiUrl}/${id}/photo`, formData);
  }

  clearPhoto(id: number): Observable<Student> {
    return this.http.delete<Student>(`${this.apiUrl}/${id}/photo`);
  }

  deleteStudent(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  downloadBulkTemplate(): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/bulk/template`, { responseType: 'blob' });
  }

  bulkUpload(file: File): Observable<StudentBulkUploadResponse> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<StudentBulkUploadResponse>(`${this.apiUrl}/bulk/upload`, formData);
  }

  downloadBulkResults(result: StudentBulkUploadResponse): Observable<Blob> {
    return this.http.post(`${this.apiUrl}/bulk/results-excel`, result, { responseType: 'blob' });
  }
}
