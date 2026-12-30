import { TestBed } from '@angular/core/testing';
import { MemberStatsTableComponent } from './member-stats-table.component';

describe('MemberStatsTableComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MemberStatsTableComponent],
    }).compileComponents();
  });

  it('renders member statistics, overdue badge, and unassigned notice', () => {
    const fixture = TestBed.createComponent(MemberStatsTableComponent);
    fixture.componentRef.setInput('stats', {
      projectId: 'p1',
      projectName: 'Alpha',
      unassignedTasks: 2,
      members: [
        {
          userId: 'u1',
          fullName: 'Alice Dev',
          email: 'alice@company.com',
          roles: ['EMPLOYEE'],
          isActive: true,
          todoCount: 1,
          doingCount: 1,
          doneCount: 2,
          pendingCount: 2,
          overdueCount: 1,
          totalTasks: 4,
          completionPercent: 50,
        },
      ],
    });
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Alice Dev');
    expect(text).toContain('1 overdue');
    expect(text).toContain('50%');
    expect(text).toContain('2 unassigned tasks');
  });
});
