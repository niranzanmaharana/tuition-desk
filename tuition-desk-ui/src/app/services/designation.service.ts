import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { Designation } from '../models/designation.model';

@Injectable({ providedIn: 'root' })
export class DesignationService {
  private readonly apiUrl = `${API_ORIGIN}/api/designations`;

  constructor(private http: HttpClient) {}

  list(activeOnly = false): Observable<Designation[]> {
    const params = new HttpParams().set('activeOnly', String(activeOnly));
    return this.http.get<Designation[]>(this.apiUrl, { params });
  }

  get(id: number): Observable<Designation> {
    return this.http.get<Designation>(`${this.apiUrl}/${id}`);
  }

  create(payload: Designation): Observable<Designation> {
    return this.http.post<Designation>(this.apiUrl, payload);
  }

  update(id: number, payload: Partial<Designation>): Observable<Designation> {
    return this.http.put<Designation>(`${this.apiUrl}/${id}`, payload);
  }

  deactivate(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
