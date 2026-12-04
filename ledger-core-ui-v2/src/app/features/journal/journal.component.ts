import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Account, EntryType, JournalEntry, Period } from '../../core/models/ledger.models';
import { AuthService } from '../../core/services/auth.service';
import { LedgerApiService } from '../../core/services/ledger-api.service';
import { NotificationService } from '../../core/services/notification.service';
import { CanDirective } from '../../shared/directives/can.directive';
import { IconComponent } from '../../shared/ui/icon.component';
import { ModalComponent } from '../../shared/ui/modal.component';

interface JournalLineDraft {
  accountId: string;
  debitAmount: number | null;
  creditAmount: number | null;
  memo: string;
}

@Component({
  selector: 'app-journal',
  standalone: true,
  imports: [DatePipe, DecimalPipe, FormsModule, IconComponent, ModalComponent, CanDirective],
  templateUrl: './journal.component.html',
})
export class JournalComponent implements OnInit {
  private readonly api = inject(LedgerApiService);
  private readonly auth = inject(AuthService);
  private readonly notifications = inject(NotificationService);

  protected readonly accounts = signal<Account[]>([]);
  protected readonly periods = signal<Period[]>([]);
  protected readonly entries = signal<JournalEntry[]>([]);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly composing = signal(false);
  protected readonly reversing = signal<JournalEntry | null>(null);
  protected readonly expandedId = signal<string | null>(null);
  protected readonly entryTypes: EntryType[] = ['STANDARD', 'ADJUSTING', 'REVERSING', 'CLOSING'];

  protected reference = '';
  protected description = '';
  protected entryType: EntryType = 'STANDARD';
  protected currency = 'INR';
  protected postingDate = new Date().toISOString().slice(0, 10);
  protected periodId = '';
  protected reversalReason = '';
  protected reversalPeriodId = '';

  protected readonly lines = signal<JournalLineDraft[]>([this.emptyLine(), this.emptyLine()]);
  protected readonly totalDebit = computed(() => this.sum('debitAmount'));
  protected readonly totalCredit = computed(() => this.sum('creditAmount'));
  protected readonly balanced = computed(
    () => this.totalDebit() > 0 && Math.abs(this.totalDebit() - this.totalCredit()) < 0.0001
  );

  ngOnInit(): void {
    this.load();
    if (this.auth.can('ACCOUNT_READ')) {
      this.api.listAccounts().subscribe({
        next: (page) => this.accounts.set(page.content),
        error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Failed to Load Accounts'),
      });
    }
    if (this.auth.can('PERIOD_READ')) {
      this.api.listPeriods().subscribe({
        next: (page) => this.periods.set(page.content),
        error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Failed to Load Periods'),
      });
    }
  }

  protected load(): void {
    this.loading.set(true);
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

  protected toggle(entry: JournalEntry): void {
    this.expandedId.update((current) => (current === entry.id ? null : entry.id));
  }

  protected addLine(): void {
    this.lines.update((lines) => [...lines, this.emptyLine()]);
  }

  protected removeLine(index: number): void {
    if (this.lines().length > 2) {
      this.lines.update((lines) => lines.filter((_, lineIndex) => lineIndex !== index));
    }
  }

  protected updateLine(index: number, patch: Partial<JournalLineDraft>): void {
    this.lines.update((lines) => lines.map((line, lineIndex) => (lineIndex === index ? { ...line, ...patch } : line)));
  }

  protected openCompose(): void {
    this.composing.set(true);
  }

  protected post(): void {
    if (!this.description.trim()) {
      this.notifications.error('Enter a description before posting.', 'Description Required');
      return;
    }
    const requestLines = this.lines().map((line) => ({
      accountId: line.accountId,
      debitAmount: Number(line.debitAmount || 0),
      creditAmount: Number(line.creditAmount || 0),
      memo: line.memo.trim() || undefined,
    }));
    const invalid = requestLines.some(
      (line) => !line.accountId || (line.debitAmount > 0) === (line.creditAmount > 0) || line.debitAmount < 0 || line.creditAmount < 0
    );
    if (invalid || !this.balanced()) {
      this.notifications.error(
        'Each line needs one positive side, and total debits must equal total credits.',
        'Journal Entry Is Not Balanced'
      );
      return;
    }

    this.saving.set(true);
    const postingDate = new Date(`${this.postingDate}T00:00:00.000Z`).toISOString();
    this.api
      .postJournalEntry({
        reference: this.reference.trim() || undefined,
        sourceType: 'MANUAL_JOURNAL',
        entryType: this.entryType,
        postingDate,
        transactionDate: postingDate,
        description: this.description.trim(),
        periodId: this.periodId.trim() || undefined,
        currency: this.currency.trim().toUpperCase(),
        lines: requestLines,
      })
      .subscribe({
        next: (entry) => {
          this.saving.set(false);
          this.composing.set(false);
          this.notifications.success(`Posted journal entry ${entry.entryNumber}`, 'Entry Posted');
          this.reference = '';
          this.description = '';
          this.lines.set([this.emptyLine(), this.emptyLine()]);
          this.load();
        },
        error: (error: HttpErrorResponse) => {
          this.saving.set(false);
          this.notifications.fromHttpError(error, 'Post Journal Entry Failed');
        },
      });
  }

  protected reverse(): void {
    const entry = this.reversing();
    if (!entry) {
      return;
    }
    if (!this.reversalReason.trim()) {
      this.notifications.error('Enter an audit reason before reversing an entry.', 'Reason Required');
      return;
    }
    this.saving.set(true);
    this.api.reverseJournalEntry(entry.id, this.reversalReason.trim(), this.reversalPeriodId.trim() || undefined).subscribe({
      next: (reversal) => {
        this.saving.set(false);
        this.reversing.set(null);
        this.reversalReason = '';
        this.reversalPeriodId = '';
        this.notifications.success(`Reversal ${reversal.entryNumber} posted.`, 'Entry Reversed');
        this.load();
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.notifications.fromHttpError(error, 'Reversal Failed');
      },
    });
  }

  private sum(side: 'debitAmount' | 'creditAmount'): number {
    return this.lines().reduce((total, line) => total + Number(line[side] || 0), 0);
  }

  private emptyLine(): JournalLineDraft {
    return { accountId: '', debitAmount: null, creditAmount: null, memo: '' };
  }
}
