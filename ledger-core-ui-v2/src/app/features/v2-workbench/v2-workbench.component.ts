import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AccountsV2Component } from '../accounts-v2/accounts-v2.component';
import { JournalV2Component } from '../journal-v2/journal-v2.component';
import { PeriodsV2Component } from '../periods-v2/periods-v2.component';
import { ReportsV2Component } from '../reports-v2/reports-v2.component';
import { TemplatesV2Component } from '../templates-v2/templates-v2.component';
import { LedgerV2TenantService } from '../../core/services/ledger-v2-tenant.service';
import { NotificationService } from '../../core/services/notification.service';

export type WorkspaceSection = 'accounts' | 'journal' | 'periods' | 'reports' | 'templates';

@Component({
  selector: 'app-v2-workbench',
  standalone: true,
  imports: [
    FormsModule,
    AccountsV2Component,
    JournalV2Component,
    PeriodsV2Component,
    ReportsV2Component,
    TemplatesV2Component,
  ],
  templateUrl: './v2-workbench.component.html',
  styleUrl: './v2-workbench.component.scss',
})
export class V2WorkbenchComponent {
  private readonly tenantService = inject(LedgerV2TenantService);
  private readonly notifications = inject(NotificationService);

  readonly tenantId = signal(this.tenantService.tenantId());
  readonly activeSection = signal<WorkspaceSection>('accounts');
  tenantIdInput = this.tenantId();

  readonly sections: {
    id: WorkspaceSection;
    label: string;
    title: string;
    description: string;
    shortcut: string;
  }[] = [
    {
      id: 'accounts',
      label: 'Accounts',
      title: 'Chart of accounts',
      description: 'Organize account classifications and posting controls.',
      shortcut: '01',
    },
    {
      id: 'journal',
      label: 'Journal',
      title: 'Journal entries',
      description: 'Create balanced entries and review recent activity.',
      shortcut: '02',
    },
    {
      id: 'periods',
      label: 'Periods',
      title: 'Accounting periods',
      description: 'Manage fiscal periods and their audited lifecycle.',
      shortcut: '03',
    },
    {
      id: 'reports',
      label: 'Reports',
      title: 'Financial reports',
      description: 'Explore statements generated from the v2 ledger.',
      shortcut: '04',
    },
    {
      id: 'templates',
      label: 'Templates',
      title: 'Journal templates',
      description: 'Post consistent entries from tenant-specific templates.',
      shortcut: '05',
    },
  ];

  currentSection() {
    return this.sections.find((section) => section.id === this.activeSection()) ?? this.sections[0];
  }

  selectSection(section: WorkspaceSection): void {
    this.activeSection.set(section);
  }

  applyTenant(): void {
    const tenantId = this.tenantIdInput.trim();
    if (!tenantId) {
      this.notifications.error('Enter a tenant ID before loading v2 data.', 'Tenant Required');
      return;
    }
    this.tenantService.setTenantId(tenantId);
    this.tenantId.set(tenantId);
  }
}
