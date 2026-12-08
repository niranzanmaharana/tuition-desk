import { AsyncPipe, NgClass, NgFor, NgIf } from '@angular/common';
import { Component, HostListener, OnDestroy, inject } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { Subscription, filter, map, startWith } from 'rxjs';
import { UserMenuComponent } from './components/auth/user-menu/user-menu.component';
import { AuthService } from './services/auth.service';
import { ThemeService } from './services/theme.service';

interface NavItem {
  label: string;
  path: string;
  icon: string;
  exact?: boolean;
  roles?: string[];
}

interface NavGroup {
  label: string;
  items: NavItem[];
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, NgIf, NgFor, NgClass, AsyncPipe, UserMenuComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnDestroy {
  title = 'TuitionDesk';
  readonly currentYear = new Date().getFullYear();
  sidebarOpen = false;
  sidebarCollapsed = false;
  pageTitle = 'Dashboard';
  currentPath = '/';

  private readonly router = inject(Router);
  private readonly routeSub: Subscription;

  readonly navGroups: NavGroup[] = [
    {
      label: 'Overview',
      items: [
        { label: 'Dashboard', path: '/dashboard', icon: 'fa-gauge-high', exact: true },
        { label: 'Activity', path: '/activity-logs', icon: 'fa-clock-rotate-left' },
        { label: 'Institutes', path: '/tenants', icon: 'fa-building', roles: ['PLATFORM_ADMIN'] }
      ]
    },
    {
      label: 'Academics',
      items: [
        { label: 'Subjects', path: '/subjects', icon: 'fa-book' },
        { label: 'Courses', path: '/courses', icon: 'fa-graduation-cap' },
        { label: 'Batches', path: '/batches', icon: 'fa-layer-group' }
      ]
    },
    {
      label: 'Students & fees',
      items: [
        { label: 'Students', path: '/students', icon: 'fa-users', exact: true },
        {
          label: 'Enroll',
          path: '/enrollments/new',
          icon: 'fa-user-check',
          exact: true,
          roles: ['ORG_ADMIN', 'MANAGER']
        },
        { label: 'Fees', path: '/fees', icon: 'fa-receipt' }
      ]
    },
    {
      label: 'Reports',
      items: [
        { label: 'Payment report', path: '/reports', icon: 'fa-chart-column' }
      ]
    }
  ];

  readonly settingsNavItems: NavItem[] = [
    { label: 'Update profile', path: '/profile', icon: 'fa-id-card', exact: true },
    { label: 'Institute settings', path: '/institute', icon: 'fa-building', exact: true, roles: ['ORG_ADMIN'] },
    { label: 'Staff', path: '/users', icon: 'fa-users-gear', exact: true, roles: ['ORG_ADMIN'] },
    { label: 'Change password', path: '/change-password', icon: 'fa-key', exact: true }
  ];

  constructor(
    public auth: AuthService,
    public theme: ThemeService
  ) {
    this.routeSub = this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      map((e) => e.urlAfterRedirects),
      startWith(this.router.url)
    ).subscribe((url) => {
      this.currentPath = url.split('?')[0];
      this.pageTitle = this.resolvePageTitle(url);
      if (this.isMobile()) {
        this.sidebarOpen = false;
      }
    });
  }

  isNavActive(item: NavItem): boolean {
    if (item.exact) {
      return this.currentPath === item.path;
    }
    return this.currentPath === item.path || this.currentPath.startsWith(`${item.path}/`);
  }

  ngOnDestroy(): void {
    this.routeSub.unsubscribe();
  }

  visibleNavGroups(role: string | undefined): NavGroup[] {
    return this.navGroups
      .map((group) => ({
        label: group.label,
        items: group.items.filter((item) => this.isNavItemVisible(item, role))
      }))
      .filter((group) => group.items.length > 0);
  }

  visibleSettings(role: string | undefined): NavItem[] {
    return this.settingsNavItems.filter((item) => {
      if (!item.roles?.length) {
        return true;
      }
      return !!role && item.roles.includes(role);
    });
  }

  private isNavItemVisible(item: NavItem, role: string | undefined): boolean {
    if (!item.roles?.length) {
      return role !== 'PLATFORM_ADMIN';
    }
    return !!role && item.roles.includes(role);
  }

  toggleSidebar(): void {
    if (this.isMobile()) {
      this.sidebarOpen = !this.sidebarOpen;
      return;
    }
    this.sidebarCollapsed = !this.sidebarCollapsed;
  }

  closeMobileSidebar(): void {
    this.sidebarOpen = false;
  }

  toggleTheme(): void {
    this.theme.toggle();
  }

  @HostListener('window:resize')
  onResize(): void {
    if (!this.isMobile()) {
      this.sidebarOpen = false;
    }
  }

  private isMobile(): boolean {
    return typeof window !== 'undefined' && window.innerWidth < 992;
  }

  private resolvePageTitle(url: string): string {
    const path = url.split('?')[0];
    if (path.startsWith('/dashboard')) return 'Dashboard';
    if (path.startsWith('/students')) return 'Students';
    if (path.startsWith('/courses')) return 'Courses';
    if (path.startsWith('/batches')) return 'Batches';
    if (path.startsWith('/subjects')) return 'Subjects';
    if (path.startsWith('/enrollments')) return 'Enrollment';
    if (path.startsWith('/fees')) return 'Fees';
    if (path.startsWith('/reports')) return 'Payment report';
    if (path.startsWith('/activity-logs')) return 'Activity logs';
    if (path === '/tenants/new') return 'Add institute';
    if (path.startsWith('/tenants/') && path.endsWith('/edit')) return 'Edit institute';
    if (path.startsWith('/tenants/') && path.endsWith('/admins')) return 'Tenant admins';
    if (path.startsWith('/tenants')) return 'Institutes';
    if (path.startsWith('/profile')) return 'Update profile';
    if (path.startsWith('/change-password')) return 'Change password';
    if (path.startsWith('/institute')) return 'Institute settings';
    return 'TuitionDesk';
  }

}
