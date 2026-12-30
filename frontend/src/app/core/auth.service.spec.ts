import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('stores access token and routes users to their role dashboard on login', () => {
    service.login('emp@company.com', 'StrongPass123!').subscribe((user) => {
      expect(user.email).toBe('emp@company.com');
      expect(service.accessToken).toBe('jwt-token-abc');
      expect(service.isAuthenticated()).toBe(true);
      expect(service.defaultDashboardRoute()).toBe('/dashboard/employee');
    });

    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush({
      data: {
        accessToken: 'jwt-token-abc',
        tokenType: 'Bearer',
        expiresInSeconds: 900,
        user: {
          id: 'u1',
          email: 'emp@company.com',
          fullName: 'Employee One',
          isActive: true,
          roles: ['EMPLOYEE'],
          permissions: ['projects:read_assigned', 'tasks:read', 'tasks:update_status', 'dashboard:employee'],
          createdAt: '2026-01-01T00:00:00Z',
          updatedAt: '2026-01-01T00:00:00Z',
        },
      },
    });
  });

  it('routes Super Admin, Admin, and Project Manager to distinct dashboards', () => {
    const base = {
      id: 'u2',
      email: 'x@company.com',
      fullName: 'X',
      isActive: true,
      permissions: [],
      createdAt: '',
      updatedAt: '',
    };

    service.user.set({ ...base, roles: ['SUPER_ADMIN'] });
    expect(service.defaultDashboardRoute()).toBe('/dashboard/super-admin');

    service.user.set({ ...base, roles: ['ADMIN'] });
    expect(service.defaultDashboardRoute()).toBe('/dashboard/admin');

    service.user.set({ ...base, roles: ['PROJECT_MANAGER'] });
    expect(service.defaultDashboardRoute()).toBe('/dashboard/manager');
  });
});
