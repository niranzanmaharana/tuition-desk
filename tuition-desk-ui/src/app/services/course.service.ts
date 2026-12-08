import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { Course } from '../models/course.model';
import { LIST_PAGE_SIZE, PageResponse } from '../models/page.model';

export interface CourseSearchParams {
  page?: number;
  size?: number;
  name?: string | null;
  code?: string | null;
  includeInactive?: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class CourseService {
  private apiUrl = `${API_ORIGIN}/api/courses`;

  constructor(private http: HttpClient) {}

  createCourse(course: Course): Observable<Course> {
    return this.http.post<Course>(this.apiUrl, course);
  }

  searchCourses(params: CourseSearchParams = {}): Observable<PageResponse<Course>> {
    let httpParams = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? LIST_PAGE_SIZE))
      .set('includeInactive', String(!!params.includeInactive));
    if (params.name?.trim()) {
      httpParams = httpParams.set('name', params.name.trim());
    }
    if (params.code?.trim()) {
      httpParams = httpParams.set('code', params.code.trim());
    }
    return this.http.get<PageResponse<Course>>(this.apiUrl, { params: httpParams });
  }

  getAllCourses(): Observable<Course[]> {
    return this.http.get<Course[]>(this.apiUrl);
  }

  getActiveCourses(): Observable<Course[]> {
    return this.http.get<Course[]>(`${this.apiUrl}/active`);
  }

  getCourseById(id: number): Observable<Course> {
    return this.http.get<Course>(`${this.apiUrl}/${id}`);
  }

  updateCourse(id: number, course: Course): Observable<Course> {
    return this.http.put<Course>(`${this.apiUrl}/${id}`, course);
  }

  deactivateCourse(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
