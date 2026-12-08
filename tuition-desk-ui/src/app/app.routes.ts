import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth.guard';
import { roleGuard } from './core/role.guard';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./components/auth/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'tenants/new',
    canActivate: [authGuard, roleGuard('PLATFORM_ADMIN')],
    loadComponent: () => import('./components/tenants/tenant-form/tenant-form.component').then(m => m.TenantFormComponent)
  },
  {
    path: 'tenants/:id/edit',
    canActivate: [authGuard, roleGuard('PLATFORM_ADMIN')],
    loadComponent: () => import('./components/tenants/tenant-form/tenant-form.component').then(m => m.TenantFormComponent)
  },
  {
    path: 'tenants/:id/admins',
    canActivate: [authGuard, roleGuard('PLATFORM_ADMIN')],
    loadComponent: () =>
      import('./components/tenants/tenant-admins/tenant-admins.component').then(m => m.TenantAdminsComponent)
  },
  {
    path: 'tenants',
    canActivate: [authGuard, roleGuard('PLATFORM_ADMIN')],
    loadComponent: () => import('./components/tenants/tenant-list/tenant-list.component').then(m => m.TenantListComponent)
  },
  {
    path: 'profile',
    canActivate: [authGuard],
    loadComponent: () => import('./components/auth/profile/profile.component').then(m => m.ProfileComponent)
  },
  {
    path: 'change-password',
    canActivate: [authGuard],
    loadComponent: () => import('./components/auth/change-password/change-password.component').then(m => m.ChangePasswordComponent)
  },
  {
    path: 'institute',
    canActivate: [authGuard, roleGuard('ORG_ADMIN')],
    loadComponent: () =>
      import('./components/org/institute-settings/institute-settings.component').then(
        (m) => m.InstituteSettingsComponent
      )
  },
  {
    path: '',
    canActivate: [authGuard],
    children: [
      {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
      },
      {
        path: 'dashboard',
        loadComponent: () =>
          import('./components/dashboard/dashboard.component').then((m) => m.DashboardComponent)
      },
      {
        path: 'subjects',
        loadComponent: () => import('./components/subject/subject-list/subject-list.component').then(m => m.SubjectListComponent)
      },
      {
        path: 'subjects/:id',
        loadComponent: () => import('./components/subject/subject-detail/subject-detail.component').then(m => m.SubjectDetailComponent)
      },
      {
        path: 'courses',
        loadComponent: () => import('./components/course/course-list/course-list.component').then(m => m.CourseListComponent)
      },
      {
        path: 'courses/new',
        canActivate: [roleGuard('ORG_ADMIN', 'MANAGER')],
        loadComponent: () => import('./components/course/course-form/course-form.component').then(m => m.CourseFormComponent)
      },
      {
        path: 'courses/:id/edit',
        canActivate: [roleGuard('ORG_ADMIN', 'MANAGER')],
        loadComponent: () => import('./components/course/course-form/course-form.component').then(m => m.CourseFormComponent)
      },
      {
        path: 'courses/:id',
        loadComponent: () => import('./components/course/course-detail/course-detail.component').then(m => m.CourseDetailComponent)
      },
      {
        path: 'batches',
        loadComponent: () => import('./components/batch/batch-list/batch-list.component').then(m => m.BatchListComponent)
      },
      {
        path: 'batches/new',
        canActivate: [roleGuard('ORG_ADMIN', 'MANAGER')],
        loadComponent: () => import('./components/batch/batch-form/batch-form.component').then(m => m.BatchFormComponent)
      },
      {
        path: 'batches/:id/edit',
        canActivate: [roleGuard('ORG_ADMIN', 'MANAGER')],
        loadComponent: () => import('./components/batch/batch-form/batch-form.component').then(m => m.BatchFormComponent)
      },
      {
        path: 'batches/:id',
        loadComponent: () => import('./components/batch/batch-detail/batch-detail.component').then(m => m.BatchDetailComponent)
      },
      {
        path: 'students',
        loadComponent: () => import('./components/student/student-list/student-list.component').then(m => m.StudentListComponent)
      },
      {
        path: 'students/new',
        canActivate: [roleGuard('ORG_ADMIN', 'MANAGER', 'REGISTRAR')],
        loadComponent: () => import('./components/student/student-form/student-form.component').then(m => m.StudentFormComponent)
      },
      {
        path: 'students/bulk-upload',
        canActivate: [roleGuard('ORG_ADMIN', 'MANAGER')],
        loadComponent: () => import('./components/student/student-bulk-upload/student-bulk-upload.component').then(m => m.StudentBulkUploadComponent)
      },
      {
        path: 'students/:id/edit',
        canActivate: [roleGuard('ORG_ADMIN', 'MANAGER')],
        loadComponent: () => import('./components/student/student-form/student-form.component').then(m => m.StudentFormComponent)
      },
      {
        path: 'students/:id',
        loadComponent: () => import('./components/student/student-detail/student-detail.component').then(m => m.StudentDetailComponent)
      },
      {
        path: 'enrollments/new',
        canActivate: [roleGuard('ORG_ADMIN', 'MANAGER')],
        loadComponent: () => import('./components/enrollment/enrollment-form/enrollment-form.component').then(m => m.EnrollmentFormComponent)
      },
      {
        path: 'enrollments/bulk',
        canActivate: [roleGuard('ORG_ADMIN', 'MANAGER')],
        loadComponent: () =>
          import('./components/enrollment/bulk-enrollment/bulk-enrollment.component').then(
            (m) => m.BulkEnrollmentComponent
          )
      },
      {
        path: 'users',
        canActivate: [roleGuard('ORG_ADMIN')],
        loadComponent: () =>
          import('./components/users/staff-user-list/staff-user-list.component').then(
            (m) => m.StaffUserListComponent
          )
      },
      {
        path: 'fees',
        loadComponent: () => import('./components/fee-payment/fee-payment-list/fee-payment-list.component').then(m => m.FeePaymentListComponent)
      },
      {
        path: 'fees/new',
        loadComponent: () => import('./components/fee-payment/fee-payment-form/fee-payment-form.component').then(m => m.FeePaymentFormComponent)
      },
      {
        path: 'fees/:id',
        loadComponent: () => import('./components/fee-payment/fee-payment-detail/fee-payment-detail.component').then(m => m.FeePaymentDetailComponent)
      },
      {
        path: 'reports',
        loadComponent: () => import('./components/reports/reports-dashboard/reports-dashboard.component').then(m => m.ReportsDashboardComponent)
      },
      {
        path: 'activity-logs',
        loadComponent: () =>
          import('./components/activity-log/activity-log-list/activity-log-list.component').then(
            (m) => m.ActivityLogListComponent
          )
      }
    ]
  },
  {
    path: '**',
    redirectTo: 'login'
  }
];
