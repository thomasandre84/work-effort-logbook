import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WorkTimeComponent } from './work-time.component';

describe('WorkTimeComponent', () => {
  let component: WorkTimeComponent;
  let fixture: ComponentFixture<WorkTimeComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WorkTimeComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WorkTimeComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('workTime', {
      id: '1', workId: '1',
      startTime: new Date('2024-01-01T08:00:00Z'), endTime: new Date('2024-01-01T09:00:00Z'),
      workingMinutes: 60
    });
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
