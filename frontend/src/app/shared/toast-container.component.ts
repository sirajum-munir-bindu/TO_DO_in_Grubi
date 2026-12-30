import { Component, inject } from '@angular/core';
import { ToastService } from '../core/toast.service';

@Component({
  selector: 'app-toast-container',
  standalone: true,
  template: `
    <div class="toast-stack" aria-live="polite">
      @for (t of toastService.toasts(); track t.id) {
        <div class="toast" [class]="'toast toast-' + t.kind">
          <div class="toast-body">
            <strong>{{ t.title }}</strong>
            @if (t.message) {
              <p>{{ t.message }}</p>
            }
          </div>
          <button type="button" class="toast-close" (click)="toastService.dismiss(t.id)" aria-label="Dismiss">×</button>
        </div>
      }
    </div>
  `,
  styles: [`
    .toast-stack {
      position: fixed;
      top: 18px;
      right: 18px;
      z-index: 2000;
      display: flex;
      flex-direction: column;
      gap: 10px;
      max-width: 390px;
      width: calc(100vw - 36px);
    }
    .toast {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: 12px;
      background: #fff;
      border: 1px solid var(--border-color);
      border-left-width: 4px;
      border-radius: var(--radius-md);
      box-shadow: var(--shadow-lg);
      padding: 12px 14px;
    }
    .toast-success { border-left-color: var(--success); }
    .toast-error { border-left-color: var(--danger); }
    .toast-warning { border-left-color: var(--warning); }
    .toast-info { border-left-color: var(--info); }
    .toast-body strong { display: block; font-size: 13px; color: var(--text-primary); }
    .toast-body p { margin-top: 2px; font-size: 12.5px; color: var(--text-secondary); }
    .toast-close {
      border: none;
      background: transparent;
      font-size: 18px;
      line-height: 1;
      color: var(--text-muted);
      cursor: pointer;
      padding: 0 2px;
    }
  `],
})
export class ToastContainerComponent {
  readonly toastService = inject(ToastService);
}
