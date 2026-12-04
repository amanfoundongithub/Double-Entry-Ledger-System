import { Routes } from '@angular/router';
import { authGuard, guestGuard, permissionGuard } from './core/guards/auth.guards';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    title: 'Sign in · LedgerCore',
    loadComponent: () => import('./features/auth/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'change-password',
    canActivate: [authGuard],
    title: 'Change password · LedgerCore',
    loadComponent: () =>
      import('./features/auth/change-password.component').then((m) => m.ChangePasswordComponent),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell.component').then((m) => m.ShellComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        title: 'Dashboard · LedgerCore',
        loadComponent: () => import('./features/dashboard/dashboard.component').then((m) => m.DashboardComponent),
      },
      {
        path: 'accounts',
        title: 'Accounts · LedgerCore',
        canActivate: [permissionGuard('ACCOUNT_READ')],
        loadComponent: () => import('./features/accounts/accounts.component').then((m) => m.AccountsComponent),
      },
      {
        path: 'journal',
        title: 'Journal · LedgerCore',
        canActivate: [permissionGuard('JOURNAL_READ')],
        loadComponent: () => import('./features/journal/journal.component').then((m) => m.JournalComponent),
      },
      {
        path: 'periods',
        title: 'Periods · LedgerCore',
        canActivate: [permissionGuard('PERIOD_READ')],
        loadComponent: () => import('./features/periods/periods.component').then((m) => m.PeriodsComponent),
      },
      {
        path: 'templates',
        title: 'Templates · LedgerCore',
        canActivate: [permissionGuard('TEMPLATE_READ')],
        loadComponent: () => import('./features/templates/templates.component').then((m) => m.TemplatesComponent),
      },
      {
        path: 'reports',
        title: 'Reports · LedgerCore',
        canActivate: [permissionGuard('REPORT_READ')],
        loadComponent: () => import('./features/reports/reports.component').then((m) => m.ReportsComponent),
      },
      {
        path: 'admin/users',
        title: 'Users · LedgerCore',
        canActivate: [permissionGuard('USER_READ')],
        loadComponent: () => import('./features/admin/users/users.component').then((m) => m.UsersComponent),
      },
      {
        path: 'admin/roles',
        title: 'Roles · LedgerCore',
        canActivate: [permissionGuard('USER_READ')],
        loadComponent: () => import('./features/admin/roles/roles.component').then((m) => m.RolesComponent),
      },
      {
        path: 'admin/audit',
        title: 'Audit trail · LedgerCore',
        canActivate: [permissionGuard('AUDIT_READ')],
        loadComponent: () => import('./features/admin/audit/audit.component').then((m) => m.AuditComponent),
      },
      {
        path: 'admin/organization',
        title: 'Organization · LedgerCore',
        canActivate: [permissionGuard('TENANT_UPDATE')],
        loadComponent: () =>
          import('./features/admin/organization/organization.component').then((m) => m.OrganizationComponent),
      },
      {
        path: 'platform/organizations',
        title: 'Organizations · LedgerCore',
        canActivate: [permissionGuard('TENANT_MANAGE')],
        loadComponent: () =>
          import('./features/platform/organizations/organizations.component').then((m) => m.OrganizationsComponent),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
