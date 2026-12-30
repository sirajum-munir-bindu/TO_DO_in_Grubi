import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { EmployeeDashboardComponent } from './employee-dashboard.component';

describe('EmployeeDashboardComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EmployeeDashboardComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('displays Pending Work count and badge from TODO + DOING tasks', () => {
    const fixture = TestBed.createComponent(EmployeeDashboardComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/dashboard/employee').flush({
      data: {
        myProjectsCount: 1,
        assignedTasksCount: 3,
        todoCount: 1,
        doingCount: 0,
        doneCount: 2,
        projects: [],
        upcomingDeadlines: [],
        recentlyUpdated: [],
      },
    });
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Pending Work');
    expect(text).toContain('Pending');
    expect(text).toContain('1 to do · 0 in progress');
  });

  it('displays All Clear when no pending work remains', () => {
    const fixture = TestBed.createComponent(EmployeeDashboardComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/dashboard/employee').flush({
      data: {
        myProjectsCount: 1,
        assignedTasksCount: 2,
        pendingCount: 0,
        todoCount: 0,
        doingCount: 0,
        doneCount: 2,
        projects: [],
        upcomingDeadlines: [],
        recentlyUpdated: [],
      },
    });
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('All Clear');
    expect(text).toContain('All assigned work completed');
  });
});
