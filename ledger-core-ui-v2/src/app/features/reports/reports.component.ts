import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Account } from '../../core/models/ledger.models';
import {
  AccountLedgerReport,
  BalanceSheetReport,
  CashFlowReport,
  IncomeStatementReport,
  StatementLine,
  TrialBalanceReport,
} from '../../core/models/report.models';
import { AuthService } from '../../core/services/auth.service';
import { LedgerApiService } from '../../core/services/ledger-api.service';
import { NotificationService } from '../../core/services/notification.service';
import { IconComponent } from '../../shared/ui/icon.component';

type ReportType = 'trial-balance' | 'income-statement' | 'balance-sheet' | 'cash-flow' | 'account-ledger';

interface FlatLine {
  code: string;
  name: string;
  amount: number;
  depth: number;
}

@Component({
  selector: 'app-reports',
  standalone: true,
  imports: [DatePipe, DecimalPipe, FormsModule, IconComponent],
  templateUrl: './reports.component.html',
})
export class ReportsComponent implements OnInit {
  private readonly api = inject(LedgerApiService);
  private readonly auth = inject(AuthService);
  private readonly notifications = inject(NotificationService);

  protected readonly accounts = signal<Account[]>([]);
  protected readonly loading = signal(false);
  protected readonly trial = signal<TrialBalanceReport | null>(null);
  protected readonly income = signal<IncomeStatementReport | null>(null);
  protected readonly balance = signal<BalanceSheetReport | null>(null);
  protected readonly cash = signal<CashFlowReport | null>(null);
  protected readonly ledger = signal<AccountLedgerReport | null>(null);
  protected readonly generated = signal<ReportType | null>(null);

  protected readonly reportTypes: { id: ReportType; label: string; description: string }[] = [
    { id: 'trial-balance', label: 'Trial balance', description: 'Debits, credits, and net balances by account.' },
    { id: 'income-statement', label: 'Income statement', description: 'Revenue and expenses over a date range.' },
    { id: 'balance-sheet', label: 'Balance sheet', description: 'Assets, liabilities, and equity at a point in time.' },
    { id: 'cash-flow', label: 'Cash flow', description: 'Operating, investing, and financing cash movements.' },
    { id: 'account-ledger', label: 'Account ledger', description: 'Account activity with running balances.' },
  ];

  protected reportType: ReportType = 'trial-balance';
  protected asOfDate = new Date().toISOString().slice(0, 10);
  protected startDate = new Date(Date.UTC(new Date().getFullYear(), new Date().getMonth(), 1)).toISOString().slice(0, 10);
  protected endDate = new Date().toISOString().slice(0, 10);
  protected accountId = '';
  protected currency = 'INR';

  ngOnInit(): void {
    if (this.auth.can('ACCOUNT_READ')) {
      this.api.listAccounts().subscribe({
        next: (page) => this.accounts.set(page.content),
        error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Failed to Load Accounts'),
      });
    }
    this.run();
  }

  protected description(): string {
    return this.reportTypes.find((report) => report.id === this.reportType)?.description ?? '';
  }

  protected label(type: ReportType | null): string {
    return this.reportTypes.find((report) => report.id === type)?.label ?? 'Report';
  }

  protected canRunLedger(): boolean {
    return this.auth.can('ACCOUNT_READ', 'JOURNAL_READ');
  }

  protected flatten(lines: StatementLine[], depth = 0): FlatLine[] {
    return lines.flatMap((line) => [
      { code: line.accountCode, name: line.accountName, amount: line.amount, depth },
      ...this.flatten(line.subLines ?? [], depth + 1),
    ]);
  }

  protected run(): void {
    if (this.reportType === 'account-ledger' && !this.accountId) {
      this.notifications.error('Select an account to run its ledger report.', 'Account Required');
      return;
    }

    const asOf = new Date(`${this.asOfDate}T23:59:59.999Z`).toISOString();
    const start = new Date(`${this.startDate}T00:00:00.000Z`).toISOString();
    const end = new Date(`${this.endDate}T23:59:59.999Z`).toISOString();
    const currency = this.currency.trim().toUpperCase();
    const type = this.reportType;

    this.loading.set(true);
    const fail = (error: HttpErrorResponse) => {
      this.loading.set(false);
      this.notifications.fromHttpError(error, 'Report Failed');
    };
    const done = () => {
      this.loading.set(false);
      this.generated.set(type);
    };

    switch (type) {
      case 'trial-balance':
        this.api.getTrialBalance(asOf, currency).subscribe({ next: (r) => { this.trial.set(r); done(); }, error: fail });
        break;
      case 'income-statement':
        this.api.getIncomeStatement(start, end, currency).subscribe({ next: (r) => { this.income.set(r); done(); }, error: fail });
        break;
      case 'balance-sheet':
        this.api.getBalanceSheet(asOf, currency).subscribe({ next: (r) => { this.balance.set(r); done(); }, error: fail });
        break;
      case 'cash-flow':
        this.api.getCashFlowStatement(start, end, currency).subscribe({ next: (r) => { this.cash.set(r); done(); }, error: fail });
        break;
      case 'account-ledger':
        this.api.getAccountLedger(this.accountId, this.startDate, this.endDate).subscribe({ next: (r) => { this.ledger.set(r); done(); }, error: fail });
        break;
    }
  }
}
