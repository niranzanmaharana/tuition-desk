import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { EntitlementModule, TenantEntitlements } from '../models/entitlement.model';

@Injectable({ providedIn: 'root' })
export class EntitlementApiService {
  private readonly catalogUrl = `${API_ORIGIN}/api/entitlements`;
  private readonly tenantsUrl = `${API_ORIGIN}/api/tenants`;

  constructor(private http: HttpClient) {}

  getCatalog(): Observable<EntitlementModule[]> {
    return this.http.get<EntitlementModule[]>(`${this.catalogUrl}/catalog`);
  }

  getTenantEntitlements(tenantId: number): Observable<TenantEntitlements> {
    return this.http.get<TenantEntitlements>(`${this.tenantsUrl}/${tenantId}/entitlements`);
  }

  updateTenantEntitlements(tenantId: number, payload: TenantEntitlements): Observable<TenantEntitlements> {
    return this.http.put<TenantEntitlements>(`${this.tenantsUrl}/${tenantId}/entitlements`, payload);
  }
}
