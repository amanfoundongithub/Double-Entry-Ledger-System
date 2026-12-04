import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  Account,
  AccountType,
  CashFlowCategory,
  CreateAccountRequest,
  NormalSide,
} from '../../core/models/ledger.models';
import { LedgerApiService } from '../../core/services/ledger-api.service';
import { NotificationService } from '../../core/services/notification.service';
import { CanDirective } from '../../shared/directives/can.directive';
import { IconComponent } from '../../shared/ui/icon.component';
import { ModalComponent } from '../../shared/ui/modal.component';

@Component({
  selector: 'app-accounts',
  standalone: true,
  imports: [FormsModule, IconComponent, ModalComponent, CanDirective],
  templateUrl: './accounts.component.html',
})
export class AccountsComponent implements OnInit {
  private readonly api = inject(LedgerApiService);
  private readonly notifications = inject(NotificationService);

  protected readonly accounts = signal<Account[]>([]);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly creating = signal(false);
  protected readonly search = signal('');
  protected readonly typeFilter = signal<AccountType | ''>('');

  protected readonly accountTypes: AccountType[] = ['ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE'];
  protected readonly normalSides: NormalSide[] = ['DEBIT', 'CREDIT'];
  protected readonly cashFlowCategories: CashFlowCategory[] = ['NONE', 'OPERATING', 'INVESTING', 'FINANCING'];

  protected readonly visible = computed(() => {
    const term = this.search().trim().toLowerCase();
    const type = this.typeFilter();
    return this.accounts().filter(
      (account) =>
        (!type || account.type === type) &&
        (!term || account.code.toLowerCase().includes(term) || account.name.toLowerCase().includes(term))
    );
  });

  protected draft: CreateAccountRequest = this.emptyDraft();

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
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

  protected openCreate(): void {
    this.draft = this.emptyDraft();
    this.creating.set(true);
  }

  protected create(): void {
    if (!this.draft.code.trim() || !this.draft.name.trim() || !this.draft.reason.trim()) {
      this.notifications.error('Code, name, and audit reason are required.', 'Check Account Details');
      return;
    }

    this.saving.set(true);
    this.api
      .createAccount({
        ...this.draft,
        code: this.draft.code.trim().toUpperCase(),
        name: this.draft.name.trim(),
        currency: this.draft.currency.trim().toUpperCase(),
        description: this.draft.description?.trim() || undefined,
        reason: this.draft.reason.trim(),
      })
      .subscribe({
        next: (created) => {
          this.accounts.update((accounts) => [...accounts, created].sort((a, b) => a.code.localeCompare(b.code)));
          this.saving.set(false);
          this.creating.set(false);
          this.notifications.success(`Created ${created.code} · ${created.name}`, 'Account Created');
        },
        error: (error: HttpErrorResponse) => {
          this.saving.set(false);
          this.notifications.fromHttpError(error, 'Create Account Failed');
        },
      });
  }

  protected toggleActive(account: Account): void {
    const request = account.active
      ? this.api.deactivateAccount(account.id, 'Deactivated from LedgerCore UI')
      : this.api.activateAccount(account.id, 'Reactivated from LedgerCore UI');
    request.subscribe({
      next: (updated) => {
        this.accounts.update((accounts) => accounts.map((item) => (item.id === updated.id ? updated : item)));
        this.notifications.success(`${updated.code} is now ${updated.active ? 'active' : 'inactive'}.`, 'Account Updated');
      },
      error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Update Account Failed'),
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
      reason: 'Created in LedgerCore UI',
    };
  }
}
