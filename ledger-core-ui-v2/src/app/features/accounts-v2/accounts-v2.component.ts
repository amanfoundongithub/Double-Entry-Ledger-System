import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, OnChanges, signal, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  Account,
  AccountType,
  CashFlowCategory,
  CreateAccountRequest,
  NormalSide,
} from '../../core/models/ledger-v2.models';
import { LedgerV2ApiService } from '../../core/services/ledger-v2-api.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-accounts-v2',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './accounts-v2.component.html',
})
export class AccountsV2Component implements OnChanges {
  readonly tenantId = input.required<string>();

  private readonly api = inject(LedgerV2ApiService);
  private readonly notifications = inject(NotificationService);

  readonly accounts = signal<Account[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly accountTypes: AccountType[] = ['ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE'];
  readonly normalSides: NormalSide[] = ['DEBIT', 'CREDIT'];
  readonly cashFlowCategories: CashFlowCategory[] = ['NONE', 'OPERATING', 'INVESTING', 'FINANCING'];

  draft: CreateAccountRequest = this.emptyDraft();

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['tenantId']) {
      this.loadAccounts();
    }
  }

  loadAccounts(): void {
    this.loading.set(true);
    this.api.listAccounts().subscribe({
      next: (page) => {
        this.accounts.set(page.content);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Accounts');
      },
    });
  }

  createAccount(): void {
    if (!this.draft.code.trim() || !this.draft.name.trim() || !this.draft.reason.trim()) {
      this.notifications.error('Code, name, and audit reason are required.', 'Check Account Details');
      return;
    }

    this.saving.set(true);
    this.api.createAccount({
      ...this.draft,
      code: this.draft.code.trim().toUpperCase(),
      name: this.draft.name.trim(),
      currency: this.draft.currency.trim().toUpperCase(),
      description: this.draft.description?.trim() || undefined,
      reason: this.draft.reason.trim(),
    }).subscribe({
      next: (created) => {
        this.accounts.update((accounts) => [...accounts, created].sort((a, b) => a.code.localeCompare(b.code)));
        this.saving.set(false);
        this.notifications.success(`Created ${created.code} · ${created.name}`, 'Account Created');
        this.draft = this.emptyDraft();
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.notifications.fromHttpError(error, 'Create Account Failed');
      },
    });
  }

  private emptyDraft(): CreateAccountRequest {
    return {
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
  }
}
