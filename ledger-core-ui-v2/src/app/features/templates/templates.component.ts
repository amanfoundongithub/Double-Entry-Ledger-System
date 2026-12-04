import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { InstantiateTemplateRequest, Template } from '../../core/models/ledger.models';
import { LedgerApiService } from '../../core/services/ledger-api.service';
import { NotificationService } from '../../core/services/notification.service';
import { CanDirective } from '../../shared/directives/can.directive';
import { IconComponent } from '../../shared/ui/icon.component';
import { ModalComponent } from '../../shared/ui/modal.component';

@Component({
  selector: 'app-templates',
  standalone: true,
  imports: [FormsModule, IconComponent, ModalComponent, CanDirective],
  templateUrl: './templates.component.html',
})
export class TemplatesComponent implements OnInit {
  private readonly api = inject(LedgerApiService);
  private readonly notifications = inject(NotificationService);

  protected readonly templates = signal<Template[]>([]);
  protected readonly loading = signal(true);
  protected readonly posting = signal(false);
  protected readonly selected = signal<Template | null>(null);

  protected baseAmount = '';
  protected reference = '';
  protected descriptionOverride = '';
  protected periodId = '';
  protected postingDate = new Date().toISOString().slice(0, 10);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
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

  protected instantiate(): void {
    const template = this.selected();
    if (!template) {
      return;
    }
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
      postingDate: this.postingDate ? new Date(`${this.postingDate}T00:00:00.000Z`).toISOString() : undefined,
    };

    this.posting.set(true);
    this.api.instantiateTemplate(template.code, request).subscribe({
      next: (entry) => {
        this.posting.set(false);
        this.selected.set(null);
        this.notifications.success(`Posted ${entry.entryNumber} from ${template.code}.`, 'Template Posted');
      },
      error: (error: HttpErrorResponse) => {
        this.posting.set(false);
        this.notifications.fromHttpError(error, 'Template Posting Failed');
      },
    });
  }
}
