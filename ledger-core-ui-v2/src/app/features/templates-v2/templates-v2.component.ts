import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, OnChanges, signal, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { InstantiateTemplateRequest, Template } from '../../core/models/ledger-v2.models';
import { LedgerV2ApiService } from '../../core/services/ledger-v2-api.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-templates-v2',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './templates-v2.component.html',
})
export class TemplatesV2Component implements OnChanges {
  readonly tenantId = input.required<string>();

  private readonly api = inject(LedgerV2ApiService);
  private readonly notifications = inject(NotificationService);

  readonly templates = signal<Template[]>([]);
  readonly loading = signal(false);
  readonly postingCode = signal<string | null>(null);

  baseAmount = '';
  reference = '';
  descriptionOverride = '';
  periodId = '';
  postingDate = new Date().toISOString().slice(0, 10);

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['tenantId']) {
      this.loadTemplates();
    }
  }

  loadTemplates(): void {
    this.loading.set(true);
    this.api.listTemplates().subscribe({
      next: (page) => {
        this.templates.set(page.content);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Templates');
      },
    });
  }

  instantiate(template: Template): void {
    const amount = this.baseAmount.trim() ? Number(this.baseAmount) : undefined;
    if (amount !== undefined && (!Number.isFinite(amount) || amount <= 0)) {
      this.notifications.error('Base amount must be a positive number.', 'Check Template Amount');
      return;
    }

    const request: InstantiateTemplateRequest = {
      baseAmount: amount,
      reference: this.reference.trim() || undefined,
      descriptionOverride: this.descriptionOverride.trim() || undefined,
      periodId: this.periodId.trim() || undefined,
      postingDate: this.postingDate
        ? new Date(`${this.postingDate}T00:00:00.000Z`).toISOString()
        : undefined,
    };

    this.postingCode.set(template.code);
    this.api.instantiateTemplate(template.code, request).subscribe({
      next: (entry) => {
        this.postingCode.set(null);
        this.notifications.success(`Posted ${entry.entryNumber} from ${template.code}.`, 'Template Posted');
      },
      error: (error: HttpErrorResponse) => {
        this.postingCode.set(null);
        this.notifications.fromHttpError(error, 'Template Posting Failed');
      },
    });
  }
}
