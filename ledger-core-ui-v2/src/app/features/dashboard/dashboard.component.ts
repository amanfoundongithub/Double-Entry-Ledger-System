import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconName } from '../../shared/ui/icon.component';
import { Permission, Tenant } from '../../core/models/identity.models';
import { JournalEntry, Page, Period } from '../../core/models/ledger.models';
import { TrialBalanceReport } from '../../core/models/report.models';
import { AuthService } from '../../core/services/auth.service';
import { IdentityApiService } from '../../core/services/identity-api.service';
import { LedgerApiService } from '../../core/services/ledger-api.service';
import { CountUpDirective } from '../../shared/directives/count-up.directive';
import { IconComponent } from '../../shared/ui/icon.component';

interface QuickAction {
  label: string;
  hint: string;
  path: string;
  icon: IconName;
  permission: Permission;
}

const QUICK_ACTIONS: QuickAction[] = [
  { label: 'Post a journal entry', hint: 'Record a balanced transaction', path: '/journal', icon: 'journal', permission: 'JOURNAL_POST' },
  { label: 'Add an account', hint: 'Extend the chart of accounts', path: '/accounts', icon: 'accounts', permission: 'ACCOUNT_WRITE' },
  { label: 'Run a report', hint: 'Statements and trial balance', path: '/reports', icon: 'reports', permission: 'REPORT_READ' },
  { label: 'Manage periods', hint: 'Close or reopen the books', path: '/periods', icon: 'periods', permission: 'PERIOD_MANAGE' },
  { label: 'Invite a teammate', hint: 'Create a user and assign roles', path: '/admin/users', icon: 'users', permission: 'USER_MANAGE' },
  { label: 'Create an organization', hint: 'Onboard a new tenant', path: '/platform/organizations', icon: 'globe', permission: 'TENANT_MANAGE' },
];

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [RouterLink, DatePipe, DecimalPipe, IconComponent, CountUpDirective],
  templateUrl: './dashboard.component.html',
})
export class DashboardComponent implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly ledger = inject(LedgerApiService);
  private readonly identity = inject(IdentityApiService);

  protected readonly accounts = signal<Page<{ active: boolean }> | null>(null);
  protected readonly periods = signal<Period[] | null>(null);
  protected readonly entries = signal<Page<JournalEntry> | null>(null);
  protected readonly trialBalance = signal<TrialBalanceReport | null>(null);
  protected readonly tenants = signal<Tenant[] | null>(null);

  protected readonly activeAccounts = computed(() => this.accounts()?.content.filter((account) => account.active).length ?? 0);
  protected readonly openPeriods = computed(
    () => this.periods()?.filter((period) => period.status === 'OPEN' || period.status === 'ADJUSTING').length ?? 0
  );
  protected readonly activeTenants = computed(() => this.tenants()?.filter((tenant) => tenant.status === 'ACTIVE').length ?? 0);
  protected readonly suspendedTenants = computed(() => (this.tenants()?.length ?? 0) - this.activeTenants());

  protected readonly actions = computed(() => QUICK_ACTIONS.filter((action) => this.auth.can(action.permission)));

  protected readonly greeting = computed(() => {
    const hour = new Date().getHours();
    const part = hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening';
    return `${part}, ${(this.auth.user()?.displayName ?? '').split(' ')[0]}`;
  });

  ngOnInit(): void {
    const settle = <T>(set: (value: T) => void) => ({ next: set, error: () => undefined });

    if (this.auth.can('ACCOUNT_READ')) {
      this.ledger.listAccounts().subscribe(settle((page) => this.accounts.set(page)));
    }
    if (this.auth.can('PERIOD_READ')) {
      this.ledger.listPeriods().subscribe(settle((page) => this.periods.set(page.content)));
    }
    if (this.auth.can('JOURNAL_READ')) {
      this.ledger.listJournalEntries().subscribe(settle((page) => this.entries.set(page)));
    }
    if (this.auth.can('REPORT_READ')) {
      this.ledger
        .getTrialBalance(new Date().toISOString(), 'INR')
        .subscribe(settle((report) => this.trialBalance.set(report)));
    }
    if (this.auth.can('TENANT_MANAGE')) {
      this.identity.listTenants({ size: 100 }).subscribe(settle((page) => this.tenants.set(page.content)));
    }
  }
}
