import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { Batch } from '../models/batch.model';
import { LIST_PAGE_SIZE, PageResponse } from '../models/page.model';

export interface BatchSearchParams {
  page?: number;
  size?: number;
  name?: string | null;
  code?: string | null;
  courseId?: number | null;
  includeInactive?: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class BatchService {
  private apiUrl = `${API_ORIGIN}/api/batches`;

  constructor(private http: HttpClient) {}

  createBatch(batch: Batch): Observable<Batch> {
    return this.http.post<Batch>(this.apiUrl, batch);
  }

  searchBatches(params: BatchSearchParams = {}): Observable<PageResponse<Batch>> {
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
    if (params.courseId != null) {
      httpParams = httpParams.set('courseId', String(params.courseId));
    }
    return this.http.get<PageResponse<Batch>>(this.apiUrl, { params: httpParams });
  }

  getAllBatches(courseId?: number): Observable<Batch[]> {
    let params = new HttpParams();
    if (courseId != null) {
      params = params.set('courseId', courseId);
    }
    return this.http.get<Batch[]>(this.apiUrl, { params });
  }

  getActiveBatches(): Observable<Batch[]> {
    return this.http.get<Batch[]>(`${this.apiUrl}/active`);
  }

  getBatchById(id: number): Observable<Batch> {
    return this.http.get<Batch>(`${this.apiUrl}/${id}`);
  }

  updateBatch(id: number, batch: Batch): Observable<Batch> {
    return this.http.put<Batch>(`${this.apiUrl}/${id}`, batch);
  }

  deactivateBatch(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
