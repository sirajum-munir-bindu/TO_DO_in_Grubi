import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-confirm-dialog',
  standalone: true,
  template: `
    @if (open) {
      <div class="modal-backdrop" (click)="cancelled.emit()">
        <div class="modal-panel" style="max-width: 420px" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <h3>{{ title }}</h3>
          </div>
          <p style="color: var(--text-secondary); font-size: 13.5px">{{ message }}</p>
          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" (click)="cancelled.emit()">Cancel</button>
            <button type="button" class="btn" [class.btn-danger]="destructive" [class.btn-primary]="!destructive" (click)="confirmed.emit()">
              {{ confirmLabel }}
            </button>
          </div>
        </div>
      </div>
    }
  `,
})
export class ConfirmDialogComponent {
  @Input() open = false;
  @Input() title = 'Confirm Action';
  @Input() message = 'Are you sure you want to proceed?';
  @Input() confirmLabel = 'Confirm';
  @Input() destructive = true;
  @Output() confirmed = new EventEmitter<void>();
  @Output() cancelled = new EventEmitter<void>();
}
