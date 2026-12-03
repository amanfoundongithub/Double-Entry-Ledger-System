import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import {
  Account,
  AccountType,
  CashFlowCategory,
  CreateAccountRequest,
  EntryType,
  InstantiateTemplateRequest,
  JournalEntry,
  NormalSide,
  Period,
  PeriodStatus,
  Template,
} from '../../core/models/ledger-v2.models';
import { LedgerV2ApiService } from '../../core/services/ledger-v2-api.service';
import { LedgerV2TenantService } from '../../core/services/ledger-v2-tenant.service';
import { NotificationService } from '../../core/services/notification.service';

type WorkspaceSection = 'accounts' | 'journal' | 'periods' | 'reports' | 'templates';
type ReportType = 'trial-balance' | 'income-statement' | 'balance-sheet' | 'cash-flow' | 'account-ledger';

interface JournalLineDraft {
  accountId: string;
  debitAmount: number | null;
  creditAmount: number | null;
  memo: string;
}

@Component({
  selector: 'app-v2-workbench',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './v2-workbench.component.html',
  styleUrl: './v2-workbench.component.scss',
})
export class V2WorkbenchComponent implements OnInit {
  private readonly api = inject(LedgerV2ApiService);
  private readonly tenantService = inject(LedgerV2TenantService);
  private readonly notifications = inject(NotificationService);

  readonly sections: { id: WorkspaceSection; label: string }[] = [
    { id: 'accounts', label: 'Accounts' },
    { id: 'journal', label: 'Journal' },
    { id: 'periods', label: 'Periods' },
    { id: 'reports', label: 'Reports' },
    { id: 'templates', label: 'Templates' },
  ];
  readonly accountTypes: AccountType[] = ['ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE'];
  readonly normalSides: NormalSide[] = ['DEBIT', 'CREDIT'];
  readonly cashFlowCategories: CashFlowCategory[] = ['NONE', 'OPERATING', 'INVESTING', 'FINANCING'];
  readonly entryTypes: EntryType[] = ['STANDARD', 'ADJUSTING', 'REVERSING', 'CLOSING'];
  readonly reportTypes: { id: ReportType; label: string }[] = [
    { id: 'trial-balance', label: 'Trial balance' },
    { id: 'income-statement', label: 'Income statement' },
    { id: 'balance-sheet', label: 'Balance sheet' },
    { id: 'cash-flow', label: 'Cash flow' },
    { id: 'account-ledger', label: 'Account ledger' },
  ];

  readonly activeSection = signal<WorkspaceSection>('accounts');
  readonly accounts = signal<Account[]>([]);
  readonly journalEntries = signal<JournalEntry[]>([]);
  readonly periods = signal<Period[]>([]);
  readonly templates = signal<Template[]>([]);
  readonly reportResult = signal<unknown | null>(null);
  readonly loadingAccounts = signal(false);
  readonly loadingJournal = signal(false);
  readonly loadingPeriods = signal(false);
  readonly loadingTemplates = signal(false);
  readonly loadingReport = signal(false);
  readonly busy = signal(false);

  tenantIdInput = '';
  reportType: ReportType = 'trial-balance';
  reportAsOfDate = new Date().toISOString().slice(0, 10);
  reportStartDate = new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().slice(0, 10);
  reportEndDate = new Date().toISOString().slice(0, 10);
  reportAccountId = '';
  reportCurrency = 'INR';

  accountDraft: CreateAccountRequest = {
    code: '',
    name: '',
    type: 'ASSET',
    normalSide: 'DEBIT',
    cashFlowCategory: 'NONE',
    cashEquivalent: false,
    contra: false,
    currency: 'INR',
    description: '',
    allowDirectPosting: true,
    reason: 'Created in LedgerCore UI v2',
  };

  journalReference = '';
  journalDescription = '';
  journalEntryType: EntryType = 'STANDARD';
  journalCurrency = 'INR';
  journalPostingDate = new Date().toISOString().slice(0, 10);
  journalPeriodId = '';
  reverseReason = '';
  reversePeriodId = '';
  journalLines: JournalLineDraft[] = [this.emptyJournalLine(), this.emptyJournalLine()];

  periodCode = this.currentPeriodCode();
  periodName = '';
  periodYear = new Date().getFullYear();
  periodNumber = new Date().getMonth() + 1;
  periodStartDate = new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().slice(0, 10);
  periodLastDate = new Date(new Date().getFullYear(), new Date().getMonth() + 1, 0).toISOString().slice(0, 10);
  periodReason = '';

  templateBaseAmount = '';
  templateReference = '';
  templateDescription = '';
  templatePeriodId = '';

  ngOnInit(): void {
    this.tenantIdInput = this.tenantService.tenantId();
    this.refresh();
  }

  selectSection(section: WorkspaceSection): void {
    this.activeSection.set(section);
    this.refresh();
  }

  applyTenant(): void {
    const tenantId = this.tenantIdInput.trim();
    if (!tenantId) {
      this.notifications.error('Enter a tenant ID before loading v2 data.', 'Tenant Required');
      return;
    }

    this.tenantService.setTenantId(tenantId);
    this.accounts.set([]);
    this.journalEntries.set([]);
    this.periods.set([]);
    this.templates.set([]);
    this.reportResult.set(null);
    this.refresh();
  }

  refresh(): void {
    switch (this.activeSection()) {
      case 'accounts':
        this.loadAccounts();
        break;
      case 'journal':
        this.loadAccounts();
        this.loadPeriods();
        this.loadJournalEntries();
        break;
      case 'periods':
        this.loadPeriods();
        break;
      case 'reports':
        this.loadAccounts();
        break;
      case 'templates':
        this.loadTemplates();
        break;
    }
  }

  createAccount(): void {
    if (!this.accountDraft.code.trim() || !this.accountDraft.name.trim() || !this.accountDraft.reason.trim()) {
      this.notifications.error('Code, name, and audit reason are required.', 'Check Account Details');
      return;
    }

    const request: CreateAccountRequest = {
      ...this.accountDraft,
      code: this.accountDraft.code.trim().toUpperCase(),
      name: this.accountDraft.name.trim(),
      currency: this.accountDraft.currency.trim().toUpperCase(),
      description: this.accountDraft.description?.trim() || undefined,
      reason: this.accountDraft.reason.trim(),
    };
    this.runAction(this.api.createAccount(request), 'Account created.');
  }

  addJournalLine(): void {
    this.journalLines = [...this.journalLines, this.emptyJournalLine()];
  }

  removeJournalLine(index: number): void {
    if (this.journalLines.length > 2) {
      this.journalLines = this.journalLines.filter((_, lineIndex) => lineIndex !== index);
    }
  }

  journalTotal(side: 'debitAmount' | 'creditAmount'): number {
    return this.journalLines.reduce((total, line) => total + Number(line[side] || 0), 0);
  }

  postJournalEntry(): void {
    if (!this.journalDescription.trim() || this.journalLines.length < 2) {
      this.notifications.error('Enter a description and at least two journal lines.', 'Check Journal Entry');
      return;
    }

    const lines = this.journalLines.map((line) => ({
      accountId: line.accountId,
      debitAmount: Number(line.debitAmount || 0),
      creditAmount: Number(line.creditAmount || 0),
      memo: line.memo.trim() || undefined,
    }));
    const invalidLine = lines.some(
      (line) =>
        !line.accountId ||
        (line.debitAmount > 0) === (line.creditAmount > 0) ||
        line.debitAmount < 0 ||
        line.creditAmount < 0
    );
    const debits = this.journalTotal('debitAmount');
    const credits = this.journalTotal('creditAmount');
    if (invalidLine || debits <= 0 || Math.abs(debits - credits) > 0.0001) {
      this.notifications.error(
        'Each line needs one positive side, and total debits must equal total credits.',
        'Journal Entry Is Not Balanced'
      );
      return;
    }

    this.runAction(
      this.api.postJournalEntry({
        reference: this.journalReference.trim() || undefined,
        sourceType: 'MANUAL_JOURNAL',
        entryType: this.journalEntryType,
        postingDate: this.dateAtUtcStart(this.journalPostingDate),
        transactionDate: this.dateAtUtcStart(this.journalPostingDate),
        description: this.journalDescription.trim(),
        periodId: this.journalPeriodId.trim() || undefined,
        currency: this.journalCurrency.trim().toUpperCase(),
        lines,
      }),
      'Journal entry posted.'
    );
  }

  reverseEntry(entry: JournalEntry): void {
    if (!this.reverseReason.trim()) {
      this.notifications.error('Enter an audit reason before reversing an entry.', 'Reason Required');
      return;
    }
    this.runAction(
      this.api.reverseJournalEntry(
        entry.id,
        this.reverseReason.trim(),
        this.reversePeriodId.trim() || undefined
      ),
      `Reversal posted for ${entry.entryNumber}.`
    );
  }

  createPeriod(): void {
    if (!this.periodCode.trim() || !this.periodName.trim() || !this.periodStartDate || !this.periodLastDate) {
      this.notifications.error('Complete the period code, name, and date range.', 'Check Period Details');
      return;
    }

    this.runAction(
      this.api.createPeriod({
        periodCode: this.periodCode.trim().toUpperCase(),
        name: this.periodName.trim(),
        fiscalYear: Number(this.periodYear),
        periodNumber: Number(this.periodNumber),
        startDate: this.dateAtUtcStart(this.periodStartDate),
        endDate: this.dateAtUtcStart(this.shiftDate(this.periodLastDate, 1)),
      }),
      'Accounting period created.'
    );
  }

  runPeriodAction(period: Period, action: 'adjust' | 'close' | 'reopen' | 'lock'): void {
    let request: Observable<Period>;
    if (action === 'lock') {
      request = this.api.lockPeriod(period.periodCode);
    } else {
      if (!this.periodReason.trim()) {
        this.notifications.error('Enter an audit reason before changing a period.', 'Reason Required');
        return;
      }
      if (action === 'adjust') {
        request = this.api.startAdjustments(period.periodCode, this.periodReason.trim());
      } else if (action === 'close') {
        request = this.api.closePeriod(period.periodCode, this.periodReason.trim());
      } else {
        request = this.api.reopenPeriod(period.periodCode, this.periodReason.trim());
      }
    }
    this.runAction(request, `Period ${period.periodCode} updated.`);
  }

  runReport(): void {
    let request: Observable<unknown>;
    const asOf = this.dateAtUtcEnd(this.reportAsOfDate);
    const start = this.dateAtUtcStart(this.reportStartDate);
    const end = this.dateAtUtcEnd(this.reportEndDate);

    switch (this.reportType) {
      case 'trial-balance':
        request = this.api.getTrialBalance(asOf, this.reportCurrency.trim().toUpperCase());
        break;
      case 'income-statement':
        request = this.api.getIncomeStatement(start, end, this.reportCurrency.trim().toUpperCase());
        break;
      case 'balance-sheet':
        request = this.api.getBalanceSheet(asOf, this.reportCurrency.trim().toUpperCase());
        break;
      case 'cash-flow':
        request = this.api.getCashFlowStatement(start, end, this.reportCurrency.trim().toUpperCase());
        break;
      case 'account-ledger':
        if (!this.reportAccountId) {
          this.notifications.error('Select an account for the account ledger report.', 'Account Required');
          return;
        }
        request = this.api.getAccountLedger(this.reportAccountId, this.reportStartDate, this.reportEndDate);
        break;
    }

    this.loadingReport.set(true);
    request.subscribe({
      next: (result) => {
        this.reportResult.set(result);
        this.loadingReport.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loadingReport.set(false);
        this.notifications.fromHttpError(error, 'Report Failed');
      },
    });
  }

  instantiateTemplate(template: Template): void {
    const amount = this.templateBaseAmount.trim() ? Number(this.templateBaseAmount) : undefined;
    if (amount !== undefined && (!Number.isFinite(amount) || amount <= 0)) {
      this.notifications.error('Base amount must be a positive number.', 'Check Template Amount');
      return;
    }

    const request: InstantiateTemplateRequest = {
      baseAmount: amount,
      reference: this.templateReference.trim() || undefined,
      descriptionOverride: this.templateDescription.trim() || undefined,
      periodId: this.templatePeriodId.trim() || undefined,
    };
    this.runAction(
      this.api.instantiateTemplate(template.code, request),
      `Template ${template.code} posted as a journal entry.`
    );
  }

  periodStatusLabel(status: PeriodStatus): string {
    return status.toLowerCase().replace(/^./, (letter) => letter.toUpperCase());
  }

  private loadAccounts(): void {
    this.loadingAccounts.set(true);
    this.api.listAccounts().subscribe({
      next: (page) => {
        this.accounts.set(page.content);
        this.loadingAccounts.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loadingAccounts.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Accounts');
      },
    });
  }

  private loadJournalEntries(): void {
    this.loadingJournal.set(true);
    this.api.listJournalEntries().subscribe({
      next: (page) => {
        this.journalEntries.set(page.content);
        this.loadingJournal.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loadingJournal.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Journal Entries');
      },
    });
  }

  private loadPeriods(): void {
    this.loadingPeriods.set(true);
    this.api.listPeriods().subscribe({
      next: (page) => {
        this.periods.set(page.content);
        this.loadingPeriods.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loadingPeriods.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Periods');
      },
    });
  }

  private loadTemplates(): void {
    this.loadingTemplates.set(true);
    this.api.listTemplates().subscribe({
      next: (page) => {
        this.templates.set(page.content);
        this.loadingTemplates.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loadingTemplates.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Templates');
      },
    });
  }

  private runAction<T>(request: Observable<T>, successMessage: string): void {
    this.busy.set(true);
    request.subscribe({
      next: () => {
        this.busy.set(false);
        this.notifications.success(successMessage);
        this.refresh();
      },
      error: (error: HttpErrorResponse) => {
        this.busy.set(false);
        this.notifications.fromHttpError(error);
      },
    });
  }

  private emptyJournalLine(): JournalLineDraft {
    return { accountId: '', debitAmount: null, creditAmount: null, memo: '' };
  }

  private currentPeriodCode(): string {
    const today = new Date();
    return `${today.getUTCFullYear()}-${String(today.getUTCMonth() + 1).padStart(2, '0')}`;
  }

  private dateAtUtcStart(date: string): string {
    return new Date(`${date}T00:00:00.000Z`).toISOString();
  }

  private dateAtUtcEnd(date: string): string {
    return new Date(`${date}T23:59:59.999Z`).toISOString();
  }

  private shiftDate(date: string, days: number): string {
    const [year, month, day] = date.split('-').map(Number);
    return new Date(Date.UTC(year, month - 1, day + days)).toISOString().slice(0, 10);
  }
}
