import { Component, computed, HostListener, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { Permission } from '../core/models/identity.models';
import { AuthService } from '../core/services/auth.service';
import { ThemeService } from '../core/services/theme.service';
import { IconComponent, IconName } from '../shared/ui/icon.component';

interface NavItem {
  label: string;
  path: string;
  icon: IconName;
  permissions: Permission[];
}

interface NavSection {
  title: string;
  items: NavItem[];
}

const NAVIGATION: NavSection[] = [
  {
    title: 'Overview',
    items: [{ label: 'Dashboard', path: '/dashboard', icon: 'dashboard', permissions: [] }],
  },
  {
    title: 'Ledger',
    items: [
      { label: 'Accounts', path: '/accounts', icon: 'accounts', permissions: ['ACCOUNT_READ'] },
      { label: 'Journal', path: '/journal', icon: 'journal', permissions: ['JOURNAL_READ'] },
      { label: 'Periods', path: '/periods', icon: 'periods', permissions: ['PERIOD_READ'] },
      { label: 'Templates', path: '/templates', icon: 'templates', permissions: ['TEMPLATE_READ'] },
      { label: 'Reports', path: '/reports', icon: 'reports', permissions: ['REPORT_READ'] },
    ],
  },
  {
    title: 'Administration',
    items: [
      { label: 'Users', path: '/admin/users', icon: 'users', permissions: ['USER_READ'] },
      { label: 'Roles & access', path: '/admin/roles', icon: 'shield', permissions: ['USER_READ'] },
      { label: 'Audit trail', path: '/admin/audit', icon: 'audit', permissions: ['AUDIT_READ'] },
      { label: 'Organization', path: '/admin/organization', icon: 'building', permissions: ['TENANT_UPDATE'] },
    ],
  },
  {
    title: 'Platform',
    items: [
      { label: 'Organizations', path: '/platform/organizations', icon: 'globe', permissions: ['TENANT_MANAGE'] },
    ],
  },
];

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, IconComponent],
  templateUrl: './shell.component.html',
})
export class ShellComponent {
  protected readonly auth = inject(AuthService);
  protected readonly themeService = inject(ThemeService);
  private readonly router = inject(Router);

  protected readonly menuOpen = signal(false);
  protected readonly userMenuOpen = signal(false);

  protected readonly sections = computed(() =>
    NAVIGATION.map((section) => ({
      title: section.title,
      items: section.items.filter((item) => this.auth.can(...item.permissions)),
    })).filter((section) => section.items.length > 0)
  );

  protected readonly initials = computed(() => {
    const name = this.auth.user()?.displayName ?? '';
    return name
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((part) => part[0])
      .join('');
  });

  protected readonly primaryRole = computed(() => this.roleLabel(this.auth.roles()[0]));

  constructor() {
    this.router.events.pipe(filter((event) => event instanceof NavigationEnd)).subscribe(() => {
      this.menuOpen.set(false);
      this.userMenuOpen.set(false);
    });
  }

  @HostListener('document:click', ['$event'])
  protected closeUserMenu(event: MouseEvent): void {
    if (!(event.target as HTMLElement).closest('.user-menu')) {
      this.userMenuOpen.set(false);
    }
  }

  protected roleLabel(role: string | undefined): string {
    return (role ?? '')
      .toLowerCase()
      .split('_')
      .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
      .join(' ');
  }

  protected signOut(): void {
    this.auth.logout();
  }
}
