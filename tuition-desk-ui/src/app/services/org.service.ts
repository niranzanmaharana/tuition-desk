import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { AuthSession } from '../models/auth.model';

export interface OrgSettings {
  tenantId: number;
  name: string;
  code: string;
  address?: string | null;
  city?: string | null;
  email?: string | null;
  contactNumber?: string | null;
  website?: string | null;
  hasLogo: boolean;
  logoUrl?: string | null;
}

export interface UpdateOrgSettingsPayload {
  name: string;
  address?: string | null;
  city?: string | null;
  email?: string | null;
  contactNumber?: string | null;
  website?: string | null;
}

@Injectable({ providedIn: 'root' })
export class OrgService {
  private readonly apiUrl = `${API_ORIGIN}/api/org`;

  constructor(private http: HttpClient) {}

  getSettings(): Observable<OrgSettings> {
    return this.http.get<OrgSettings>(`${this.apiUrl}/settings`);
  }

  updateSettings(payload: UpdateOrgSettingsPayload): Observable<AuthSession> {
    return this.http.put<AuthSession>(`${this.apiUrl}/settings`, payload);
  }

  uploadLogo(file: File): Observable<AuthSession> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<AuthSession>(`${this.apiUrl}/logo`, form);
  }

  clearLogo(): Observable<AuthSession> {
    return this.http.delete<AuthSession>(`${this.apiUrl}/logo`);
  }
}
