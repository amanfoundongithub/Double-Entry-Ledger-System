import { ChangeDetectionStrategy, Component, HostListener, input, output } from '@angular/core';
import { IconComponent } from './icon.component';

/** A centered dialog with a blurred backdrop. Content is projected; actions go in `[modal-actions]`. */
@Component({
  selector: 'app-modal',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="modal-backdrop" (mousedown)="onBackdrop($event)">
      <div class="modal" [class.wide]="wide()" role="dialog" aria-modal="true" [attr.aria-label]="heading()">
        <div class="modal-head">
          <div>
            <h3>{{ heading() }}</h3>
            @if (subtitle()) {
              <p>{{ subtitle() }}</p>
            }
          </div>
          <button type="button" class="btn ghost icon sm" aria-label="Close dialog" (click)="closed.emit()">
            <app-icon name="x" [size]="18" />
          </button>
        </div>
        <div class="modal-body"><ng-content /></div>
        <div class="modal-foot"><ng-content select="[modal-actions]" /></div>
      </div>
    </div>
  `,
})
export class ModalComponent {
  readonly heading = input.required<string>();
  readonly subtitle = input('');
  readonly wide = input(false);
  readonly closed = output<void>();

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.closed.emit();
  }

  protected onBackdrop(event: MouseEvent): void {
    if (event.target === event.currentTarget) {
      this.closed.emit();
    }
  }
}
