import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { LIST_PAGE_SIZE, PageResponse } from '../models/page.model';
import { Teacher } from '../models/teacher.model';

export interface TeacherSearchParams {
  page?: number;
  size?: number;
  name?: string | null;
  joinedFrom?: string | null;
  joinedTo?: string | null;
  includeInactive?: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class TeacherService {
  private apiUrl = `${API_ORIGIN}/api/teachers`;

  constructor(private http: HttpClient) {}

  createTeacher(teacher: Teacher): Observable<Teacher> {
    return this.http.post<Teacher>(this.apiUrl, teacher);
  }

  searchTeachers(params: TeacherSearchParams = {}): Observable<PageResponse<Teacher>> {
    let httpParams = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? LIST_PAGE_SIZE))
      .set('includeInactive', String(!!params.includeInactive));

    if (params.name?.trim()) {
      httpParams = httpParams.set('name', params.name.trim());
    }
    if (params.joinedFrom) {
      httpParams = httpParams.set('joinedFrom', params.joinedFrom);
    }
    if (params.joinedTo) {
      httpParams = httpParams.set('joinedTo', params.joinedTo);
    }

    return this.http.get<PageResponse<Teacher>>(this.apiUrl, { params: httpParams });
  }

  getAllTeachers(): Observable<Teacher[]> {
    return this.http.get<Teacher[]>(this.apiUrl);
  }

  getActiveTeachers(): Observable<Teacher[]> {
    return this.http.get<Teacher[]>(`${this.apiUrl}/active`);
  }

  getTeacherById(id: number): Observable<Teacher> {
    return this.http.get<Teacher>(`${this.apiUrl}/${id}`);
  }

  updateTeacher(id: number, teacher: Teacher): Observable<Teacher> {
    return this.http.put<Teacher>(`${this.apiUrl}/${id}`, teacher);
  }

  deleteTeacher(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
