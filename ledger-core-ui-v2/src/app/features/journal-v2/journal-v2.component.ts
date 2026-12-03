import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, OnChanges, signal, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  Account,
  EntryType,
  JournalEntry,
  Period,
} from '../../core/models/ledger-v2.models';
import { LedgerV2ApiService } from '../../core/services/ledger-v2-api.service';
import { NotificationService } from '../../core/services/notification.service';

interface JournalLineDraft {
  accountId: string;
  debitAmount: number | null;
  creditAmount: number | null;
  memo: string;
}

@Component({
  selector: 'app-journal-v2',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './journal-v2.component.html',
})
export class JournalV2Component implements OnChanges {
  readonly tenantId = input.required<string>();

  private readonly api = inject(LedgerV2ApiService);
  private readonly notifications = inject(NotificationService);

  readonly accounts = signal<Account[]>([]);
  readonly periods = signal<Period[]>([]);
  readonly entries = signal<JournalEntry[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly entryTypes: EntryType[] = ['STANDARD', 'ADJUSTING', 'REVERSING', 'CLOSING'];

  reference = '';
  description = '';
  entryType: EntryType = 'STANDARD';
  currency = 'INR';
  postingDate = new Date().toISOString().slice(0, 10);
  periodId = '';
  reversalReason = '';
  reversalPeriodId = '';
  lines: JournalLineDraft[] = [this.emptyLine(), this.emptyLine()];

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['tenantId']) {
      this.loadData();
    }
  }

  loadData(): void {
    this.loading.set(true);
    this.api.listAccounts().subscribe({
      next: (page) => this.accounts.set(page.content),
      error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Failed to Load Accounts'),
    });
    this.api.listPeriods().subscribe({
      next: (page) => this.periods.set(page.content),
      error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Failed to Load Periods'),
    });
    this.api.listJournalEntries().subscribe({
      next: (page) => {
        this.entries.set(page.content);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Journal Entries');
      },
    });
  }

  total(side: 'debitAmount' | 'creditAmount'): number {
    return this.lines.reduce((sum, line) => sum + Number(line[side] || 0), 0);
  }

  addLine(): void {
    this.lines = [...this.lines, this.emptyLine()];
  }

  removeLine(index: number): void {
    if (this.lines.length > 2) {
      this.lines = this.lines.filter((_, lineIndex) => lineIndex !== index);
    }
  }

  postEntry(): void {
    if (!this.description.trim()) {
      this.notifications.error('Enter a description before posting.', 'Description Required');
      return;
    }
    const requestLines = this.lines.map((line) => ({
      accountId: line.accountId,
      debitAmount: Number(line.debitAmount || 0),
      creditAmount: Number(line.creditAmount || 0),
      memo: line.memo.trim() || undefined,
    }));
    const hasInvalidLine = requestLines.some(
      (line) =>
        !line.accountId ||
        (line.debitAmount > 0) === (line.creditAmount > 0) ||
        line.debitAmount < 0 ||
        line.creditAmount < 0
    );
    if (hasInvalidLine || this.total('debitAmount') <= 0 ||
      Math.abs(this.total('debitAmount') - this.total('creditAmount')) > 0.0001) {
      this.notifications.error(
        'Each line needs one positive side, and total debits must equal total credits.',
        'Journal Entry Is Not Balanced'
      );
      return;
    }

    this.saving.set(true);
    const postingDate = this.atUtcStart(this.postingDate);
    this.api.postJournalEntry({
      reference: this.reference.trim() || undefined,
      sourceType: 'MANUAL_JOURNAL',
      entryType: this.entryType,
      postingDate,
      transactionDate: postingDate,
      description: this.description.trim(),
      periodId: this.periodId.trim() || undefined,
      currency: this.currency.trim().toUpperCase(),
      lines: requestLines,
    }).subscribe({
      next: (entry) => {
        this.saving.set(false);
        this.notifications.success(`Posted journal entry ${entry.entryNumber}`, 'Entry Posted');
        this.reference = '';
        this.description = '';
        this.lines = [this.emptyLine(), this.emptyLine()];
        this.loadData();
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.notifications.fromHttpError(error, 'Post Journal Entry Failed');
      },
    });
  }

  reverseEntry(entry: JournalEntry): void {
    if (!this.reversalReason.trim()) {
      this.notifications.error('Enter an audit reason before reversing an entry.', 'Reason Required');
      return;
    }
    this.saving.set(true);
    this.api.reverseJournalEntry(entry.id, this.reversalReason.trim(), this.reversalPeriodId.trim() || undefined)
      .subscribe({
        next: (reversal) => {
          this.saving.set(false);
          this.notifications.success(`Reversal ${reversal.entryNumber} posted.`, 'Entry Reversed');
          this.reversalReason = '';
          this.loadData();
        },
        error: (error: HttpErrorResponse) => {
          this.saving.set(false);
          this.notifications.fromHttpError(error, 'Reversal Failed');
        },
      });
  }

  private emptyLine(): JournalLineDraft {
    return { accountId: '', debitAmount: null, creditAmount: null, memo: '' };
  }

  private atUtcStart(date: string): string {
    return new Date(`${date}T00:00:00.000Z`).toISOString();
  }
}
