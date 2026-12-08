import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { resolveAssetUrl, API_ORIGIN } from '../core/api-base';
import { AuthSession, LoginRequest, UserRole } from '../models/auth.model';

const STORAGE_KEY = 'tuitiondesk_auth';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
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

  /** Org Admin or Manager — academic writes, enrollments, student edits. */
  canManageOps(): boolean {
    return this.hasRole('ORG_ADMIN', 'MANAGER');
  }

  isOrgAdmin(): boolean {
    return this.hasRole('ORG_ADMIN');
  }

  isRegistrar(): boolean {
    return this.hasRole('REGISTRAR');
  }

  /** Persist session updates (profile / institute) and refresh logo when needed. */
  applySession(session: AuthSession): void {
    this.persist(session);
    this.syncLogoFromSession(session);
  }

  updateProfile(firstName: string, lastName: string): Observable<AuthSession> {
    return this.http.put<AuthSession>(`${this.apiUrl}/profile`, { firstName, lastName }).pipe(
      tap(profile => {
        const current = this.getSession();
        if (!current) {
          return;
        }
        this.applySession({
          ...current,
          fullName: profile.fullName,
          username: profile.username,
          role: profile.role,
          tenantName: profile.tenantName ?? current.tenantName,
          hasLogo: profile.hasLogo ?? current.hasLogo,
          logoUrl: profile.logoUrl ?? current.logoUrl
        });
      })
    );
  }

  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/password`, { currentPassword, newPassword });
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
