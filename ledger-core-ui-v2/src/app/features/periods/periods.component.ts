import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CreatePeriodRequest, Period } from '../../core/models/ledger.models';
import { LedgerApiService } from '../../core/services/ledger-api.service';
import { NotificationService } from '../../core/services/notification.service';
import { CanDirective } from '../../shared/directives/can.directive';
import { IconComponent } from '../../shared/ui/icon.component';
import { ModalComponent } from '../../shared/ui/modal.component';

type Transition = 'adjust' | 'close' | 'reopen' | 'lock';

const TRANSITION_COPY: Record<Transition, { title: string; confirm: string; warning?: string }> = {
  adjust: { title: 'Start adjustments', confirm: 'Start adjustments' },
  close: { title: 'Close period', confirm: 'Close period' },
  reopen: { title: 'Reopen period', confirm: 'Reopen period' },
  lock: {
    title: 'Lock period permanently',
    confirm: 'Lock permanently',
    warning: 'A locked period can never be changed or reopened.',
  },
};

@Component({
  selector: 'app-periods',
  standalone: true,
  imports: [DatePipe, FormsModule, IconComponent, ModalComponent, CanDirective],
  templateUrl: './periods.component.html',
})
export class PeriodsComponent implements OnInit {
  private readonly api = inject(LedgerApiService);
  private readonly notifications = inject(NotificationService);

  protected readonly periods = signal<Period[]>([]);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly creating = signal(false);
  protected readonly pending = signal<{ period: Period; action: Transition } | null>(null);
  protected readonly copy = TRANSITION_COPY;

  protected code = this.currentPeriodCode();
  protected name = '';
  protected fiscalYear = new Date().getFullYear();
  protected periodNumber = new Date().getMonth() + 1;
  protected startDate = new Date(Date.UTC(new Date().getFullYear(), new Date().getMonth(), 1)).toISOString().slice(0, 10);
  protected lastDate = new Date(Date.UTC(new Date().getFullYear(), new Date().getMonth() + 1, 0)).toISOString().slice(0, 10);
  protected auditReason = '';

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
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

  protected create(): void {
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
        this.creating.set(false);
        this.name = '';
        this.notifications.success(`Created period ${period.periodCode}`, 'Period Created');
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.notifications.fromHttpError(error, 'Create Period Failed');
      },
    });
  }

  protected ask(period: Period, action: Transition): void {
    this.auditReason = '';
    this.pending.set({ period, action });
  }

  protected confirm(): void {
    const target = this.pending();
    if (!target) {
      return;
    }
    const reason = this.auditReason.trim();
    if (target.action !== 'lock' && !reason) {
      this.notifications.error('Enter an audit reason before changing a period.', 'Reason Required');
      return;
    }
    const { period, action } = target;
    const request =
      action === 'adjust'
        ? this.api.startAdjustments(period.periodCode, reason)
        : action === 'close'
          ? this.api.closePeriod(period.periodCode, reason)
          : action === 'reopen'
            ? this.api.reopenPeriod(period.periodCode, reason)
            : this.api.lockPeriod(period.periodCode);

    this.saving.set(true);
    request.subscribe({
      next: (updated) => {
        this.periods.update((periods) => periods.map((item) => (item.id === updated.id ? updated : item)));
        this.saving.set(false);
        this.pending.set(null);
        this.notifications.success(`Period ${updated.periodCode} is now ${updated.status}.`, 'Period Updated');
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.notifications.fromHttpError(error, 'Period Update Failed');
      },
    });
  }

  protected statusClass(status: string): string {
    return status === 'OPEN' ? 'success' : status === 'ADJUSTING' ? 'warning' : status === 'LOCKED' ? 'danger' : '';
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
