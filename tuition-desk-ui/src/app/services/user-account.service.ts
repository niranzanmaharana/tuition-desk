import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { StaffFeatureGrant, UserAccount } from '../models/auth.model';
import { EntitlementFeature } from '../models/entitlement.model';

@Injectable({ providedIn: 'root' })
export class UserAccountService {
  private readonly apiUrl = `${API_ORIGIN}/api/users`;

  constructor(private http: HttpClient) {}

  list(): Observable<UserAccount[]> {
    return this.http.get<UserAccount[]>(this.apiUrl);
  }

  create(payload: UserAccount): Observable<UserAccount> {
    return this.http.post<UserAccount>(this.apiUrl, payload);
  }

  update(id: number, payload: Partial<UserAccount>): Observable<UserAccount> {
    return this.http.put<UserAccount>(`${this.apiUrl}/${id}`, payload);
  }

  resetPassword(id: number, password: string): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/${id}/password`, { password });
  }

  deactivate(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  listAssignableFeatures(): Observable<EntitlementFeature[]> {
    return this.http.get<EntitlementFeature[]>(`${this.apiUrl}/assignable-features`);
  }

  getPermissions(userId: number): Observable<StaffFeatureGrant[]> {
    return this.http.get<StaffFeatureGrant[]>(`${this.apiUrl}/${userId}/permissions`);
  }

  setPermissions(userId: number, grants: StaffFeatureGrant[]): Observable<StaffFeatureGrant[]> {
    return this.http.put<StaffFeatureGrant[]>(`${this.apiUrl}/${userId}/permissions`, grants);
  }

  changeDesignation(userId: number, designationId: number): Observable<UserAccount> {
    return this.http.put<UserAccount>(`${this.apiUrl}/${userId}/designation`, { designationId });
  }
}
