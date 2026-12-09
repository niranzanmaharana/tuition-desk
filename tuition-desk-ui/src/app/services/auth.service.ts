import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { resolveAssetUrl, API_ORIGIN } from '../core/api-base';
import { AuthSession, LoginRequest, UserRole } from '../models/auth.model';
import { FeatureCodes } from '../models/entitlement.model';

const STORAGE_KEY = 'tuitiondesk_auth';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  /** Feature code constants for templates: `auth.canWriteFeature(auth.features.FEATURE_X)`. */
  readonly features = FeatureCodes;

  private readonly apiUrl = `${API_ORIGIN}/api/auth`;
  private readonly sessionSubject = new BehaviorSubject<AuthSession | null>(this.readSession());
  private readonly logoUrlSubject = new BehaviorSubject<string | null>(null);
  private preferLocalStorage = !!localStorage.getItem(STORAGE_KEY);

  readonly session$ = this.sessionSubject.asObservable();
  readonly logoUrl$ = this.logoUrlSubject.asObservable();

  constructor(
    private http: HttpClient,
    private router: Router
  ) {
    queueMicrotask(() => this.syncLogoFromSession(this.sessionSubject.value));
  }

  login(request: LoginRequest, rememberMe = false): Observable<AuthSession> {
    this.preferLocalStorage = rememberMe;
    return this.http.post<AuthSession>(`${this.apiUrl}/login`, request).pipe(
      tap(session => this.applySession(session))
    );
  }

  logout(): void {
    this.clearLogoUrl();
    sessionStorage.removeItem(STORAGE_KEY);
    localStorage.removeItem(STORAGE_KEY);
    this.preferLocalStorage = false;
    this.sessionSubject.next(null);
    this.router.navigate(['/login']);
  }

  getSession(): AuthSession | null {
    return this.sessionSubject.value;
  }

  getToken(): string | null {
    return this.sessionSubject.value?.token ?? null;
  }

  getLogoUrl(): string | null {
    return this.logoUrlSubject.value;
  }

  isLoggedIn(): boolean {
    return !!this.getToken();
  }

  hasRole(...roles: UserRole[]): boolean {
    const role = this.sessionSubject.value?.role;
    return !!role && roles.includes(role);
  }

  isPlatformAdmin(): boolean {
    return this.hasRole('PLATFORM_ADMIN');
  }

  /**
   * Org Admin, or Staff with at least one WRITE grant.
   * Prefer {@link #canWriteFeature} for feature-specific primary actions.
   */
  canManageOps(): boolean {
    if (this.hasRole('ORG_ADMIN')) {
      return true;
    }
    if (!this.hasRole('STAFF')) {
      return false;
    }
    const access = this.sessionSubject.value?.featureAccess;
    return !!access && Object.values(access).includes('WRITE');
  }

  isOrgAdmin(): boolean {
    return this.hasRole('ORG_ADMIN');
  }

  isStaff(): boolean {
    return this.hasRole('STAFF');
  }

  hasFeature(code: string): boolean {
    const session = this.sessionSubject.value;
    if (!session || session.role === 'PLATFORM_ADMIN') {
      return false;
    }
    return !!session.entitledFeatures?.includes(code);
  }

  hasAnyFeature(...codes: string[]): boolean {
    return codes.some((code) => this.hasFeature(code));
  }

  canWriteFeature(code: string): boolean {
    const session = this.sessionSubject.value;
    if (!session) {
      return false;
    }
    if (session.role === 'ORG_ADMIN') {
      return this.hasFeature(code);
    }
    return session.featureAccess?.[code] === 'WRITE';
  }

  /** Own profile photo — Platform Admin always; tenants need Image upload entitlement. */
  canManageOwnPhoto(): boolean {
    const session = this.sessionSubject.value;
    if (!session) {
      return false;
    }
    if (session.role === 'PLATFORM_ADMIN') {
      return true;
    }
    return this.canWriteFeature(FeatureCodes.FEATURE_OWN_PHOTO);
  }

  /** Persist session updates (profile / institute) and refresh logo when needed. */
  applySession(session: AuthSession): void {
    this.persist(session);
    this.syncLogoFromSession(session);
  }

  refreshSession(): Observable<AuthSession> {
    return this.http.get<AuthSession>(`${this.apiUrl}/me`).pipe(
      tap(profile => this.mergeProfileIntoSession(profile))
    );
  }

  updateProfile(payload: {
    firstName?: string;
    lastName?: string;
    contactNumber?: string;
    email?: string;
    address?: string;
  }): Observable<AuthSession> {
    return this.http.put<AuthSession>(`${this.apiUrl}/profile`, payload).pipe(
      tap(profile => this.mergeProfileIntoSession(profile))
    );
  }

  uploadPhoto(file: File): Observable<AuthSession> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<AuthSession>(`${this.apiUrl}/profile/photo`, formData).pipe(
      tap(profile => this.mergeProfileIntoSession(profile))
    );
  }

  clearPhoto(): Observable<AuthSession> {
    return this.http.delete<AuthSession>(`${this.apiUrl}/profile/photo`).pipe(
      tap(profile => this.mergeProfileIntoSession(profile))
    );
  }

  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/password`, { currentPassword, newPassword });
  }

  private mergeProfileIntoSession(profile: AuthSession): void {
    const current = this.getSession();
    if (!current) {
      return;
    }
    this.applySession({
      ...current,
      ...profile,
      token: current.token,
      fullName: profile.fullName ?? current.fullName,
      username: profile.username ?? current.username,
      role: profile.role ?? current.role,
      designationId: profile.designationId ?? current.designationId ?? null,
      designationName: profile.designationName ?? current.designationName ?? null,
      contactNumber: profile.contactNumber ?? null,
      email: profile.email ?? null,
      address: profile.address ?? null,
      tenantName: profile.tenantName ?? current.tenantName,
      hasLogo: profile.hasLogo ?? current.hasLogo,
      logoUrl: profile.logoUrl ?? current.logoUrl,
      hasPhoto: profile.hasPhoto ?? false,
      photoUrl: profile.photoUrl ?? null,
      entitledFeatures: profile.entitledFeatures ?? current.entitledFeatures,
      featureAccess: profile.featureAccess ?? current.featureAccess
    });
  }

  private syncLogoFromSession(session: AuthSession | null): void {
    if (!session?.tenantId || session.role === 'PLATFORM_ADMIN' || !session.hasLogo) {
      this.clearLogoUrl();
      return;
    }
    this.logoUrlSubject.next(resolveAssetUrl(session.logoUrl));
  }

  private clearLogoUrl(): void {
    this.logoUrlSubject.next(null);
  }

  private persist(session: AuthSession): void {
    const raw = JSON.stringify(session);
    sessionStorage.removeItem(STORAGE_KEY);
    localStorage.removeItem(STORAGE_KEY);
    if (this.preferLocalStorage) {
      localStorage.setItem(STORAGE_KEY, raw);
    } else {
      sessionStorage.setItem(STORAGE_KEY, raw);
    }
    this.sessionSubject.next(session);
  }

  private readSession(): AuthSession | null {
    const raw = localStorage.getItem(STORAGE_KEY) || sessionStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw) as AuthSession;
    } catch {
      sessionStorage.removeItem(STORAGE_KEY);
      localStorage.removeItem(STORAGE_KEY);
      return null;
    }
  }
}
