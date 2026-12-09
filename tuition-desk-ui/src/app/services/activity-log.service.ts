import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { ActivityActor, ActivityLog, ActivityLogSearchParams } from '../models/activity-log.model';
import { LIST_PAGE_SIZE, PageResponse } from '../models/page.model';

@Injectable({
  providedIn: 'root'
})
export class ActivityLogService {
  private apiUrl = `${API_ORIGIN}/api/activity-logs`;

  constructor(private http: HttpClient) {}

  search(params: ActivityLogSearchParams = {}): Observable<PageResponse<ActivityLog>> {
    let httpParams = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? LIST_PAGE_SIZE))
      .set('scope', params.scope ?? 'MINE');
    if (params.from) {
      httpParams = httpParams.set('from', params.from);
    }
    if (params.to) {
      httpParams = httpParams.set('to', params.to);
    }
    if (params.entityName?.trim()) {
      httpParams = httpParams.set('entityName', params.entityName.trim());
    }
    if (params.userId != null) {
      httpParams = httpParams.set('userId', String(params.userId));
    }
    return this.http.get<PageResponse<ActivityLog>>(this.apiUrl, { params: httpParams });
  }

  listActors(): Observable<ActivityActor[]> {
    return this.http.get<ActivityActor[]>(`${this.apiUrl}/actors`);
  }
}
