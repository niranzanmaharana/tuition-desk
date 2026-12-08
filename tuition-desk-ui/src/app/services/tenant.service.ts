import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { CreateTenantAdminRequest, Tenant, UserAccount } from '../models/auth.model';

@Injectable({
  providedIn: 'root'
})
export class TenantService {
  private readonly apiUrl = `${API_ORIGIN}/api/tenants`;

  constructor(private http: HttpClient) {}

  list(): Observable<Tenant[]> {
    return this.http.get<Tenant[]>(this.apiUrl);
  }

  create(tenant: Tenant): Observable<Tenant> {
    return this.http.post<Tenant>(this.apiUrl, tenant);
  }

  get(id: number): Observable<Tenant> {
    return this.http.get<Tenant>(`${this.apiUrl}/${id}`);
  }

  update(id: number, tenant: Partial<Tenant>): Observable<Tenant> {
    return this.http.put<Tenant>(`${this.apiUrl}/${id}`, tenant);
  }

  uploadLogo(id: number, file: File): Observable<Tenant> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<Tenant>(`${this.apiUrl}/${id}/logo`, form);
  }

  clearLogo(id: number): Observable<Tenant> {
    return this.http.delete<Tenant>(`${this.apiUrl}/${id}/logo`);
  }

  listAdmins(tenantId: number): Observable<UserAccount[]> {
    return this.http.get<UserAccount[]>(`${this.apiUrl}/${tenantId}/admins`);
  }

  createAdmin(tenantId: number, request: CreateTenantAdminRequest): Observable<UserAccount> {
    return this.http.post<UserAccount>(`${this.apiUrl}/${tenantId}/admins`, request);
  }
}
