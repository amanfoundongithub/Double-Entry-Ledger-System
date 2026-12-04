import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AccountLedgerReport,
  BalanceSheetReport,
  CashFlowReport,
  IncomeStatementReport,
  TrialBalanceReport,
} from '../models/report.models';
import {
  Account,
  CreateAccountRequest,
  CreatePeriodRequest,
  InstantiateTemplateRequest,
  JournalEntry,
  Page,
  Period,
  PostJournalEntryRequest,
  Template,
} from '../models/ledger.models';

@Injectable({ providedIn: 'root' })
export class LedgerApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v2';

  listAccounts(): Observable<Page<Account>> {
    const params = new HttpParams().set('page', 0).set('size', 100);
    return this.http.get<Page<Account>>(`${this.baseUrl}/accounts`, { params });
  }

  createAccount(request: CreateAccountRequest): Observable<Account> {
    return this.http.post<Account>(`${this.baseUrl}/accounts`, request);
  }

  deactivateAccount(accountId: string, reason: string): Observable<Account> {
    return this.http.patch<Account>(
      `${this.baseUrl}/accounts/${encodeURIComponent(accountId)}/deactivate`,
      { reason }
    );
  }

  activateAccount(accountId: string, reason: string): Observable<Account> {
    const params = new HttpParams().set('reason', reason);
    return this.http.patch<Account>(
      `${this.baseUrl}/accounts/${encodeURIComponent(accountId)}/activate`,
      null,
      { params }
    );
  }

  listJournalEntries(): Observable<Page<JournalEntry>> {
    const params = new HttpParams().set('page', 0).set('size', 25);
    return this.http.get<Page<JournalEntry>>(`${this.baseUrl}/journal-entries`, { params });
  }

  postJournalEntry(request: PostJournalEntryRequest): Observable<JournalEntry> {
    return this.http.post<JournalEntry>(`${this.baseUrl}/journal-entries`, request, {
      headers: this.idempotencyHeaders(),
    });
  }

  reverseJournalEntry(entryId: string, reason: string, periodId?: string): Observable<JournalEntry> {
    return this.http.post<JournalEntry>(
      `${this.baseUrl}/journal-entries/${encodeURIComponent(entryId)}/reverse`,
      { reason, periodId: periodId || undefined },
      { headers: this.idempotencyHeaders() }
    );
  }

  listPeriods(): Observable<Page<Period>> {
    const params = new HttpParams().set('page', 0).set('size', 100);
    return this.http.get<Page<Period>>(`${this.baseUrl}/periods`, { params });
  }

  createPeriod(request: CreatePeriodRequest): Observable<Period> {
    return this.http.post<Period>(`${this.baseUrl}/periods`, request);
  }

  startAdjustments(periodCode: string, reason: string): Observable<Period> {
    return this.http.patch<Period>(
      `${this.baseUrl}/periods/${encodeURIComponent(periodCode)}/start-adjustments`,
      { reason }
    );
  }

  closePeriod(periodCode: string, reason: string): Observable<Period> {
    return this.http.patch<Period>(
      `${this.baseUrl}/periods/${encodeURIComponent(periodCode)}/close`,
      { reason }
    );
  }

  reopenPeriod(periodCode: string, reason: string): Observable<Period> {
    return this.http.patch<Period>(
      `${this.baseUrl}/periods/${encodeURIComponent(periodCode)}/reopen`,
      { reason }
    );
  }

  lockPeriod(periodCode: string): Observable<Period> {
    return this.http.patch<Period>(
      `${this.baseUrl}/periods/${encodeURIComponent(periodCode)}/lock`,
      null
    );
  }

  listTemplates(): Observable<Page<Template>> {
    const params = new HttpParams().set('page', 0).set('size', 100);
    return this.http.get<Page<Template>>(`${this.baseUrl}/templates`, { params });
  }

  instantiateTemplate(
    code: string,
    request: InstantiateTemplateRequest
  ): Observable<JournalEntry> {
    return this.http.post<JournalEntry>(
      `${this.baseUrl}/templates/${encodeURIComponent(code)}/instantiate`,
      request,
      { headers: this.idempotencyHeaders() }
    );
  }

  getTrialBalance(asOfDate: string, currency: string): Observable<TrialBalanceReport> {
    const params = new HttpParams().set('asOfDate', asOfDate).set('currency', currency);
    return this.http.get<TrialBalanceReport>(`${this.baseUrl}/reports/trial-balance`, { params });
  }

  getIncomeStatement(startDate: string, endDate: string, currency: string): Observable<IncomeStatementReport> {
    const params = new HttpParams()
      .set('startDate', startDate)
      .set('endDate', endDate)
      .set('currency', currency);
    return this.http.get<IncomeStatementReport>(`${this.baseUrl}/reports/income-statement`, { params });
  }

  getBalanceSheet(asOfDate: string, currency: string): Observable<BalanceSheetReport> {
    const params = new HttpParams().set('asOfDate', asOfDate).set('currency', currency);
    return this.http.get<BalanceSheetReport>(`${this.baseUrl}/reports/balance-sheet`, { params });
  }

  getCashFlowStatement(startDate: string, endDate: string, currency: string): Observable<CashFlowReport> {
    const params = new HttpParams()
      .set('startDate', startDate)
      .set('endDate', endDate)
      .set('currency', currency);
    return this.http.get<CashFlowReport>(`${this.baseUrl}/reports/cash-flow`, { params });
  }

  getAccountLedger(accountId: string, startDate: string, endDate: string): Observable<AccountLedgerReport> {
    const params = new HttpParams().set('startDate', startDate).set('endDate', endDate);
    return this.http.get<AccountLedgerReport>(
      `${this.baseUrl}/reports/account-ledger/${encodeURIComponent(accountId)}`,
      { params }
    );
  }

  private idempotencyHeaders(): HttpHeaders {
    return new HttpHeaders({ 'Idempotency-Key': crypto.randomUUID() });
  }
}
