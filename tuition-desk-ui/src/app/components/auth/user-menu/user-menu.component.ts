import { AsyncPipe, NgIf } from '@angular/common';
import { Component, ElementRef, HostListener, inject } from '@angular/core';
import { Router } from '@angular/router';
import { resolveAssetUrl } from '../../../core/api-base';
import { AuthSession } from '../../../models/auth.model';
import { AuthService } from '../../../services/auth.service';

@Component({
  selector: 'app-user-menu',
  standalone: true,
  imports: [NgIf, AsyncPipe],
  templateUrl: './user-menu.component.html',
  styleUrl: './user-menu.component.css'
})
export class UserMenuComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly host = inject(ElementRef<HTMLElement>);

  readonly session$ = this.auth.session$;
  open = false;

  toggle(): void {
    this.open = !this.open;
  }

  closeMenu(): void {
    this.open = false;
  }

  displayName(session: AuthSession): string {
    return (session.fullName || session.username || '').trim();
  }

  photoUrl(session: AuthSession): string | null {
    return resolveAssetUrl(session.photoUrl);
  }

  goToProfile(): void {
    this.closeMenu();
    this.router.navigateByUrl('/profile');
  }

  goToInstitute(): void {
    this.closeMenu();
    this.router.navigateByUrl('/institute');
  }

  goToChangePassword(): void {
    this.closeMenu();
    this.router.navigateByUrl('/change-password');
  }

  logout(): void {
    this.closeMenu();
    this.auth.logout();
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.open) {
      return;
    }
    if (!this.host.nativeElement.contains(event.target as Node)) {
      this.closeMenu();
    }
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.open) {
      this.closeMenu();
    }
  }
}
