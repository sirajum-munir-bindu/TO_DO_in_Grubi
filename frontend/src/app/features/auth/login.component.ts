import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { extractApiErrorMessage } from '../../core/auth.interceptor';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="auth-page">
      <div class="auth-card">
        <div class="auth-brand">
          <div class="brand-mark">ET</div>
          <div>
            <h1>Employee Task &amp; Project Management</h1>
            <p>Sign in with your organizational account</p>
          </div>
        </div>

        @if (errorMsg()) {
          <div class="alert-error" role="alert">{{ errorMsg() }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()">
          <div class="form-field">
            <label for="email">Work Email</label>
            <input id="email" type="email" class="input" formControlName="email" placeholder="you@company.com" autocomplete="email" />
            @if (form.controls.email.touched && form.controls.email.invalid) {
              <span class="field-error">Enter a valid email address.</span>
            }
          </div>

          <div class="form-field">
            <label for="password">Password</label>
            <input id="password" type="password" class="input" formControlName="password" placeholder="••••••••••" autocomplete="current-password" />
            @if (form.controls.password.touched && form.controls.password.invalid) {
              <span class="field-error">Password is required.</span>
            }
          </div>

          <button type="submit" class="btn btn-primary submit-btn" [disabled]="loading() || form.invalid">
            {{ loading() ? 'Signing in...' : 'Sign in' }}
          </button>
        </form>

        <div class="auth-footer">
          Protected by RBAC, Argon2id, short-lived JWTs &amp; Coraza WAF
        </div>
      </div>
    </div>
  `,
  styles: [`
    .auth-page {
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 20px;
      background:
        radial-gradient(circle at 15% 20%, rgba(79, 70, 229, 0.14), transparent 40%),
        radial-gradient(circle at 85% 80%, rgba(15, 23, 42, 0.10), transparent 42%),
        var(--bg-canvas);
    }
    .auth-card {
      width: 100%;
      max-width: 430px;
      background: var(--bg-surface);
      border: 1px solid var(--border-color);
      border-radius: 16px;
      box-shadow: var(--shadow-lg);
      padding: 32px;
    }
    .auth-brand {
      display: flex;
      align-items: center;
      gap: 14px;
      margin-bottom: 24px;
    }
    .brand-mark {
      width: 44px;
      height: 44px;
      border-radius: 12px;
      background: var(--brand);
      color: #fff;
      font-weight: 700;
      font-size: 16px;
      display: grid;
      place-items: center;
      flex-shrink: 0;
    }
    h1 { font-size: 18px; font-weight: 700; color: var(--text-primary); }
    .auth-brand p { font-size: 13px; color: var(--text-muted); margin-top: 2px; }
    .alert-error {
      background: var(--danger-soft);
      border: 1px solid #fecaca;
      color: #991b1b;
      padding: 10px 12px;
      border-radius: var(--radius-sm);
      font-size: 13px;
      margin-bottom: 16px;
    }
    .submit-btn { width: 100%; padding: 10px 14px; margin-top: 6px; font-size: 14px; }
    .auth-footer {
      margin-top: 20px;
      padding-top: 14px;
      border-top: 1px solid var(--border-color);
      text-align: center;
      font-size: 11.5px;
      color: var(--text-muted);
    }
  `],
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly errorMsg = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
  });

  submit(): void {
    if (this.form.invalid || this.loading()) return;
    this.loading.set(true);
    this.errorMsg.set(null);

    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: () => {
        this.loading.set(false);
        this.router.navigateByUrl(this.auth.defaultDashboardRoute());
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMsg.set(extractApiErrorMessage(err, 'Invalid email or password.'));
      },
    });
  }
}
