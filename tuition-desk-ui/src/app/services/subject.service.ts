import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { LIST_PAGE_SIZE, PageResponse } from '../models/page.model';
import { Subject } from '../models/subject.model';

export interface SubjectSearchParams {
  page?: number;
  size?: number;
  name?: string | null;
  includeInactive?: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class SubjectService {
  private apiUrl = `${API_ORIGIN}/api/subjects`;

  constructor(private http: HttpClient) {}

  getAllSubjects(): Observable<Subject[]> {
    return this.http.get<Subject[]>(this.apiUrl);
  }

  searchSubjectsPaged(params: SubjectSearchParams = {}): Observable<PageResponse<Subject>> {
    let httpParams = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? LIST_PAGE_SIZE))
      .set('includeInactive', String(!!params.includeInactive));
    if (params.name?.trim()) {
      httpParams = httpParams.set('name', params.name.trim());
    }
    return this.http.get<PageResponse<Subject>>(this.apiUrl, { params: httpParams });
  }

  getSubjectById(id: number): Observable<Subject> {
    return this.http.get<Subject>(`${this.apiUrl}/${id}`);
  }

  searchSubjects(query = '', activeOnly = true): Observable<Subject[]> {
    let params = new HttpParams().set('activeOnly', String(activeOnly));
    if (query.trim()) {
      params = params.set('q', query.trim());
    }
    return this.http.get<Subject[]>(this.apiUrl, { params });
  }

  findOrCreate(name: string): Observable<Subject> {
    return this.http.post<Subject>(`${this.apiUrl}/find-or-create`, { name });
  }

  createSubject(subject: Subject): Observable<Subject> {
    return this.http.post<Subject>(this.apiUrl, subject);
  }

  updateSubject(id: number, subject: Subject): Observable<Subject> {
    return this.http.put<Subject>(`${this.apiUrl}/${id}`, subject);
  }

  deactivateSubject(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
