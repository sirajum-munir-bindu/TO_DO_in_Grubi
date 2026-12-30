import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { ToastService } from '../../core/toast.service';
import { KanbanBoardComponent } from './kanban-board.component';

describe('KanbanBoardComponent', () => {
  let httpMock: HttpTestingController;
  let toast: ToastService;

  const projectStub = {
    id: 'p1',
    name: 'Project Alpha',
    description: 'Core project',
    status: 'ACTIVE' as const,
    approvalStatus: 'APPROVED' as const,
    createdBy: 'pm1',
    managerId: 'pm1',
    memberCount: 2,
    taskCounts: { todo: 2, doing: 1, done: 0, total: 3 },
    progressPercent: 0,
    createdAt: '',
    updatedAt: '',
  };

  const task1 = {
    id: 't1',
    projectId: 'p1',
    projectName: 'Project Alpha',
    title: 'Active Task',
    description: '',
    assigneeId: 'empA',
    assigneeName: 'Employee A',
    createdBy: 'pm1',
    priority: 'HIGH' as const,
    status: 'DOING' as const,
    version: 2,
    createdAt: '',
    updatedAt: '',
  };

  const task2 = {
    id: 't2',
    projectId: 'p1',
    projectName: 'Project Alpha',
    title: 'Queued Task',
    description: '',
    assigneeId: 'empB',
    assigneeName: 'Employee B',
    createdBy: 'pm1',
    priority: 'MEDIUM' as const,
    status: 'TODO' as const,
    version: 1,
    createdAt: '',
    updatedAt: '',
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [KanbanBoardComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: 'p1' }) } },
        },
      ],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    toast = TestBed.inject(ToastService);
    const auth = TestBed.inject(AuthService);
    auth.user.set({
      id: 'empB',
      email: 'b@company.com',
      fullName: 'Employee B',
      isActive: true,
      roles: ['EMPLOYEE'],
      permissions: ['tasks:update_status'],
      createdAt: '',
      updatedAt: '',
    });
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('blocks moving a second task to DOING when another task is already DOING', () => {
    const fixture = TestBed.createComponent(KanbanBoardComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/projects/p1').flush({ data: projectStub });
    httpMock.expectOne('/api/projects/p1/tasks').flush({ data: [task1, task2] });
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    expect(comp.doingTasks().length).toBe(1);
    expect(comp.todoTasks().length).toBe(1);
    expect(comp.canDrag(task1)).toBe(false);
    expect(comp.canDrag(task2)).toBe(true);

    comp.moveTask(task2, 'DOING');
    httpMock.expectNone('/api/tasks/t2/status');
    expect(toast.toasts().some((t) => t.kind === 'warning')).toBe(true);
  });

  it('handles HTTP 409 Conflict from backend by showing warning and re-syncing the board', () => {
    const fixture = TestBed.createComponent(KanbanBoardComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/projects/p1').flush({ data: { ...projectStub, taskCounts: { todo: 1, doing: 0, done: 0, total: 1 } } });
    httpMock.expectOne('/api/projects/p1/tasks').flush({ data: [task2] });

    const comp = fixture.componentInstance;
    comp.moveTask(task2, 'DOING');

    const patchReq = httpMock.expectOne('/api/tasks/t2/status');
    expect(patchReq.request.method).toBe('PATCH');
    patchReq.flush(
      { error: { code: 'ONE_DOING_TASK_PER_PROJECT', message: 'Another task is already DOING.' } },
      { status: 409, statusText: 'Conflict' }
    );

    // Must re-fetch authoritative state after conflict
    httpMock.expectOne('/api/projects/p1').flush({ data: projectStub });
    httpMock.expectOne('/api/projects/p1/tasks').flush({ data: [task1, task2] });
    expect(comp.activeDoingTask()?.id).toBe('t1');
  });
});
