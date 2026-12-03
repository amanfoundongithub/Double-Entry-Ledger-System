import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, OnChanges, signal, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CreatePeriodRequest, Period, PeriodStatus } from '../../core/models/ledger-v2.models';
import { LedgerV2ApiService } from '../../core/services/ledger-v2-api.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-periods-v2',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './periods-v2.component.html',
})
export class PeriodsV2Component implements OnChanges {
  readonly tenantId = input.required<string>();

  private readonly api = inject(LedgerV2ApiService);
  private readonly notifications = inject(NotificationService);

  readonly periods = signal<Period[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);

  code = this.currentPeriodCode();
  name = '';
  fiscalYear = new Date().getFullYear();
  periodNumber = new Date().getMonth() + 1;
  startDate = new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().slice(0, 10);
  lastDate = new Date(new Date().getFullYear(), new Date().getMonth() + 1, 0).toISOString().slice(0, 10);
  auditReason = '';

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['tenantId']) {
      this.loadPeriods();
    }
  }

  loadPeriods(): void {
    this.loading.set(true);
    this.api.listPeriods().subscribe({
      next: (page) => {
        this.periods.set(page.content);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Periods');
      },
    });
  }

  createPeriod(): void {
    if (!this.code.trim() || !this.name.trim() || !this.startDate || !this.lastDate) {
      this.notifications.error('Complete the period code, name, and date range.', 'Check Period Details');
      return;
    }
    const request: CreatePeriodRequest = {
      periodCode: this.code.trim().toUpperCase(),
      name: this.name.trim(),
      fiscalYear: Number(this.fiscalYear),
      periodNumber: Number(this.periodNumber),
      startDate: this.atUtcStart(this.startDate),
      endDate: this.atUtcStart(this.shiftDate(this.lastDate, 1)),
    };
    this.saving.set(true);
    this.api.createPeriod(request).subscribe({
      next: (period) => {
        this.periods.update((periods) => [...periods, period].sort((a, b) => b.startDate.localeCompare(a.startDate)));
        this.saving.set(false);
        this.notifications.success(`Created period ${period.periodCode}`, 'Period Created');
        this.name = '';
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.notifications.fromHttpError(error, 'Create Period Failed');
      },
    });
  }

  transition(period: Period, action: 'adjust' | 'close' | 'reopen' | 'lock'): void {
    if (action !== 'lock' && !this.auditReason.trim()) {
      this.notifications.error('Enter an audit reason before changing a period.', 'Reason Required');
      return;
    }
    const request = action === 'adjust'
      ? this.api.startAdjustments(period.periodCode, this.auditReason.trim())
      : action === 'close'
        ? this.api.closePeriod(period.periodCode, this.auditReason.trim())
        : action === 'reopen'
          ? this.api.reopenPeriod(period.periodCode, this.auditReason.trim())
          : this.api.lockPeriod(period.periodCode);

    this.saving.set(true);
    request.subscribe({
      next: (updated) => {
        this.periods.update((periods) => periods.map((item) => item.id === updated.id ? updated : item));
        this.saving.set(false);
        this.notifications.success(`Period ${updated.periodCode} is now ${updated.status}.`, 'Period Updated');
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.notifications.fromHttpError(error, 'Period Update Failed');
      },
    });
  }

  statusLabel(status: PeriodStatus): string {
    return status.toLowerCase().replace(/^./, (letter) => letter.toUpperCase());
  }

  private currentPeriodCode(): string {
    const today = new Date();
    return `${today.getUTCFullYear()}-${String(today.getUTCMonth() + 1).padStart(2, '0')}`;
  }

  private atUtcStart(date: string): string {
    return new Date(`${date}T00:00:00.000Z`).toISOString();
  }

  private shiftDate(date: string, days: number): string {
    const [year, month, day] = date.split('-').map(Number);
    return new Date(Date.UTC(year, month - 1, day + days)).toISOString().slice(0, 10);
  }
}
