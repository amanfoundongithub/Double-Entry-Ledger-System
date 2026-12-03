import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AccountsComponent } from '../accounts/accounts.component';
import { JournalComponent } from '../journal/journal.component';
import { PeriodsComponent } from '../periods/periods.component';
import { ReportsComponent } from '../reports/reports.component';
import { TemplatesComponent } from '../templates/templates.component';
import { TenantService } from '../../core/services/tenant.service';
import { NotificationService } from '../../core/services/notification.service';

export type WorkspaceSection = 'accounts' | 'journal' | 'periods' | 'reports' | 'templates';

@Component({
  selector: 'app-workbench',
  standalone: true,
  imports: [
    FormsModule,
    AccountsComponent,
    JournalComponent,
    PeriodsComponent,
    ReportsComponent,
    TemplatesComponent,
  ],
  templateUrl: './workbench.component.html',
  styleUrl: './workbench.component.scss',
})
export class WorkbenchComponent {
  private readonly tenantService = inject(TenantService);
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
      description: 'Explore statements generated from the ledger.',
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
      this.notifications.error('Enter a tenant ID before loading ledger data.', 'Tenant Required');
      return;
    }
    this.tenantService.setTenantId(tenantId);
    this.tenantId.set(tenantId);
  }
}
