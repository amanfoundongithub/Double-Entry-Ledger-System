import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, OnChanges, signal, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Account } from '../../core/models/ledger-v2.models';
import { LedgerV2ApiService } from '../../core/services/ledger-v2-api.service';
import { NotificationService } from '../../core/services/notification.service';

type ReportType = 'trial-balance' | 'income-statement' | 'balance-sheet' | 'cash-flow' | 'account-ledger';

@Component({
  selector: 'app-reports-v2',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './reports-v2.component.html',
})
export class ReportsV2Component implements OnChanges {
  readonly tenantId = input.required<string>();

  private readonly api = inject(LedgerV2ApiService);
  private readonly notifications = inject(NotificationService);

  readonly accounts = signal<Account[]>([]);
  readonly result = signal<unknown | null>(null);
  readonly loading = signal(false);

  readonly reportTypes: { id: ReportType; label: string; description: string }[] = [
    { id: 'trial-balance', label: 'Trial balance', description: 'Debits, credits, and net balances by account.' },
    { id: 'income-statement', label: 'Income statement', description: 'Revenue and expenses over a date range.' },
    { id: 'balance-sheet', label: 'Balance sheet', description: 'Assets, liabilities, and equity at a point in time.' },
    { id: 'cash-flow', label: 'Cash flow', description: 'Operating, investing, and financing cash movements.' },
    { id: 'account-ledger', label: 'Account ledger', description: 'Account activity with opening and running balances.' },
  ];

  reportType: ReportType = 'trial-balance';
  asOfDate = new Date().toISOString().slice(0, 10);
  startDate = new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().slice(0, 10);
  endDate = new Date().toISOString().slice(0, 10);
  accountId = '';
  currency = 'INR';

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['tenantId']) {
      this.api.listAccounts().subscribe({
        next: (page) => this.accounts.set(page.content),
        error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Failed to Load Accounts'),
      });
    }
  }

  selectedReportLabel(): string {
    return this.reportTypes.find((report) => report.id === this.reportType)?.label ?? 'Report';
  }

  selectedReportDescription(): string {
    return this.reportTypes.find((report) => report.id === this.reportType)?.description ?? '';
  }

  runReport(): void {
    if (this.reportType === 'account-ledger' && !this.accountId) {
      this.notifications.error('Select an account to run its ledger report.', 'Account Required');
      return;
    }

    const asOf = this.atUtcEnd(this.asOfDate);
    const start = this.atUtcStart(this.startDate);
    const end = this.atUtcEnd(this.endDate);
    const currency = this.currency.trim().toUpperCase();
    const request = this.reportType === 'trial-balance'
      ? this.api.getTrialBalance(asOf, currency)
      : this.reportType === 'income-statement'
        ? this.api.getIncomeStatement(start, end, currency)
        : this.reportType === 'balance-sheet'
          ? this.api.getBalanceSheet(asOf, currency)
          : this.reportType === 'cash-flow'
            ? this.api.getCashFlowStatement(start, end, currency)
            : this.api.getAccountLedger(this.accountId, this.startDate, this.endDate);

    this.loading.set(true);
    this.result.set(null);
    request.subscribe({
      next: (report) => {
        this.result.set(report);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        this.notifications.fromHttpError(error, 'Report Failed');
      },
    });
  }

  private atUtcStart(date: string): string {
    return new Date(`${date}T00:00:00.000Z`).toISOString();
  }

  private atUtcEnd(date: string): string {
    return new Date(`${date}T23:59:59.999Z`).toISOString();
  }
}
