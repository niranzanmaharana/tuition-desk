import { AsyncPipe, NgClass, NgFor, NgIf } from '@angular/common';
import { Component, HostListener, OnDestroy, inject } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { Subscription, filter, map, startWith } from 'rxjs';
import { UserMenuComponent } from './components/auth/user-menu/user-menu.component';
import { FeatureCodes } from './models/entitlement.model';
import { AuthService } from './services/auth.service';
import { ThemeService } from './services/theme.service';

interface NavItem {
  label: string;
  path: string;
  icon: string;
  exact?: boolean;
  roles?: string[];
  /** Any of these features grants nav visibility for tenant users. */
  features?: string[];
}

/** Top-level sidebar entry: either a direct link or a collapsible submenu. */
interface NavEntry {
  id: string;
  label: string;
  icon: string;
  /** Direct link (no children). */
  path?: string;
  exact?: boolean;
  roles?: string[];
  features?: string[];
  children?: NavItem[];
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

  /** Currently expanded submenu (accordion — only one at a time). */
  openMenuId: string | null = null;

  private readonly router = inject(Router);
  private readonly routeSub: Subscription;

  readonly navEntries: NavEntry[] = [
    {
      id: 'dashboard',
      label: 'Dashboard',
      icon: 'fa-gauge-high',
      path: '/dashboard',
      exact: true,
      features: [FeatureCodes.FEATURE_DASHBOARD]
    },
    {
      id: 'activity',
      label: 'Activity',
      icon: 'fa-clock-rotate-left',
      path: '/activity-logs',
      features: [FeatureCodes.FEATURE_ACTIVITY_OWN, FeatureCodes.FEATURE_ACTIVITY_ORG]
    },
    {
      id: 'institutes',
      label: 'Institutes',
      icon: 'fa-building',
      path: '/tenants',
      roles: ['PLATFORM_ADMIN']
    },
    {
      id: 'academics',
      label: 'Academics',
      icon: 'fa-book-open',
      children: [
        { label: 'Subjects', path: '/subjects', icon: 'fa-book', features: [FeatureCodes.FEATURE_SUBJECTS] },
        { label: 'Courses', path: '/courses', icon: 'fa-graduation-cap', features: [FeatureCodes.FEATURE_COURSES] },
        { label: 'Batches', path: '/batches', icon: 'fa-layer-group', features: [FeatureCodes.FEATURE_BATCHES] }
      ]
    },
    {
      id: 'students',
      label: 'Students',
      icon: 'fa-users',
      children: [
        {
          label: 'Student list',
          path: '/students',
          icon: 'fa-list',
          exact: true,
          features: [
            FeatureCodes.FEATURE_STUDENT_REGISTER,
            FeatureCodes.FEATURE_STUDENT_EDIT,
            FeatureCodes.FEATURE_FEE_RECORD
          ]
        },
        {
          label: 'Add student',
          path: '/students/new',
          icon: 'fa-user-plus',
          exact: true,
          features: [FeatureCodes.FEATURE_STUDENT_REGISTER]
        },
        {
          label: 'Enroll',
          path: '/enrollments/new',
          icon: 'fa-user-check',
          exact: true,
          features: [FeatureCodes.FEATURE_ENROLLMENT]
        }
      ]
    },
    {
      id: 'payroll',
      label: 'Payroll',
      icon: 'fa-money-check-dollar',
      children: [
        {
          label: 'Fees',
          path: '/fees',
          icon: 'fa-receipt',
          features: [FeatureCodes.FEATURE_FEE_RECORD]
        },
        {
          label: 'Salaries',
          path: '/salaries',
          icon: 'fa-money-check-dollar',
          features: [FeatureCodes.FEATURE_SALARY_RECORD]
        },
        {
          label: 'My salary',
          path: '/my-salary',
          icon: 'fa-wallet',
          roles: ['STAFF'],
          features: [FeatureCodes.FEATURE_OWN_SALARY]
        }
      ]
    },
    {
      id: 'staff',
      label: 'Staff',
      icon: 'fa-users-gear',
      children: [
        {
          label: 'Staff list',
          path: '/users',
          icon: 'fa-list',
          exact: true,
          roles: ['ORG_ADMIN'],
          features: [FeatureCodes.FEATURE_STAFF_USERS]
        },
        {
          label: 'Add staff',
          path: '/users/new',
          icon: 'fa-user-plus',
          exact: true,
          roles: ['ORG_ADMIN'],
          features: [FeatureCodes.FEATURE_STAFF_USERS]
        }
      ]
    },
    {
      id: 'reports',
      label: 'Reports',
      icon: 'fa-chart-column',
      children: [
        {
          label: 'Payment report',
          path: '/reports',
          icon: 'fa-chart-column',
          features: [FeatureCodes.FEATURE_FEE_SHEET, FeatureCodes.FEATURE_FEE_COLLECTION_REPORT]
        },
        {
          label: 'Salary sheet',
          path: '/salary-sheet',
          icon: 'fa-table-cells',
          features: [FeatureCodes.FEATURE_SALARY_SHEET]
        }
      ]
    },
    {
      id: 'settings',
      label: 'Settings',
      icon: 'fa-gear',
      children: [
        { label: 'Update profile', path: '/profile', icon: 'fa-id-card', exact: true },
        {
          label: 'Institute settings',
          path: '/institute',
          icon: 'fa-building',
          exact: true,
          roles: ['ORG_ADMIN'],
          features: [FeatureCodes.FEATURE_INSTITUTE_PROFILE]
        },
        {
          label: 'Designations',
          path: '/designations',
          icon: 'fa-id-badge',
          exact: true,
          roles: ['ORG_ADMIN'],
          features: [FeatureCodes.FEATURE_STAFF_PERMISSIONS]
        },
        { label: 'Change password', path: '/change-password', icon: 'fa-key', exact: true }
      ]
    }
  ];

  constructor(
    public auth: AuthService,
    public theme: ThemeService
  ) {
    this.routeSub = this.router.events
      .pipe(
        filter((e): e is NavigationEnd => e instanceof NavigationEnd),
        map((e) => e.urlAfterRedirects),
        startWith(this.router.url)
      )
      .subscribe((url) => {
        this.currentPath = url.split('?')[0];
        this.pageTitle = this.resolvePageTitle(url);
        this.openActiveMenus();
        if (this.isMobile()) {
          this.sidebarOpen = false;
        }
      });
  }

  isNavActive(item: NavItem | NavEntry): boolean {
    const path = item.path;
    if (!path) {
      return false;
    }
    if (item.exact) {
      return this.currentPath === path;
    }
    return this.currentPath === path || this.currentPath.startsWith(`${path}/`);
  }

  isMenuActive(entry: NavEntry): boolean {
    if (!entry.children?.length) {
      return this.isNavActive(entry);
    }
    return entry.children.some((child) => this.isNavActive(child));
  }

  isMenuOpen(id: string): boolean {
    return this.openMenuId === id;
  }

  toggleMenu(id: string, event?: Event): void {
    event?.preventDefault();
    event?.stopPropagation();
    this.openMenuId = this.openMenuId === id ? null : id;
  }

  ngOnDestroy(): void {
    this.routeSub.unsubscribe();
  }

  visibleNavEntries(role: string | undefined): NavEntry[] {
    return this.navEntries
      .map((entry) => {
        if (!entry.children?.length) {
          return this.isNavItemVisible(entry as NavItem, role) ? entry : null;
        }
        const children = entry.children.filter((item) => this.isNavItemVisible(item, role));
        if (!children.length) {
          return null;
        }
        // Single child → flat link (no empty submenu chrome)
        if (children.length === 1) {
          const only = children[0];
          return {
            id: entry.id,
            label: only.label,
            icon: only.icon,
            path: only.path,
            exact: only.exact,
            roles: only.roles,
            features: only.features
          };
        }
        return { ...entry, children };
      })
      .filter((entry): entry is NavEntry => entry != null);
  }

  private isNavItemVisible(item: NavItem, role: string | undefined): boolean {
    if (item.roles?.length) {
      if (!role || !item.roles.includes(role)) {
        return false;
      }
    } else if (role === 'PLATFORM_ADMIN') {
      // Platform Admin only gets role-tagged platform items plus account settings
      // (profile / password) that are not feature-gated.
      if (item.features?.length) {
        return false;
      }
    }

    if (item.features?.length && role !== 'PLATFORM_ADMIN') {
      return this.auth.hasAnyFeature(...item.features);
    }
    return true;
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

  private openActiveMenus(): void {
    const active = this.navEntries.find(
      (entry) => !!entry.children?.length && this.isMenuActive(entry)
    );
    this.openMenuId = active?.id ?? null;
  }

  private isMobile(): boolean {
    return typeof window !== 'undefined' && window.innerWidth < 992;
  }

  private resolvePageTitle(url: string): string {
    const path = url.split('?')[0];
    if (path.startsWith('/dashboard')) return 'Dashboard';
    if (path === '/students/new') return 'Add student';
    if (path.startsWith('/students')) return 'Students';
    if (path.startsWith('/salaries')) return 'Salaries';
    if (path.startsWith('/salary-sheet')) return 'Salary sheet';
    if (path.startsWith('/my-salary')) return 'My salary';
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
    if (path.startsWith('/tenants/') && path.endsWith('/modules')) return 'Module access';
    if (path.startsWith('/tenants')) return 'Institutes';
    if (path.startsWith('/profile')) return 'Update profile';
    if (path.startsWith('/change-password')) return 'Change password';
    if (path.startsWith('/institute')) return 'Institute settings';
    if (path === '/designations/new') return 'Add designation';
    if (path.startsWith('/designations/') && path.endsWith('/edit')) return 'Edit designation';
    if (path.startsWith('/designations')) return 'Designations';
    if (path === '/users/new') return 'Add staff';
    if (path.startsWith('/users/') && path.endsWith('/edit')) return 'Edit staff';
    if (path.startsWith('/users/') && path.endsWith('/permissions')) return 'Manage access';
    if (path.startsWith('/users')) return 'Staff users';
    return 'TuitionDesk';
  }
}
