import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { WorkTimeCreationDialogComponent } from './work-time-creation-dialog.component';

describe('WorkTimeCreationDialogComponent', () => {
  let component: WorkTimeCreationDialogComponent;
  let fixture: ComponentFixture<WorkTimeCreationDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WorkTimeCreationDialogComponent],
      providers: [
        provideNoopAnimations(),
        { provide: MatDialogRef, useValue: jasmine.createSpyObj('MatDialogRef', ['close']) },
        { provide: MAT_DIALOG_DATA, useValue: { work: { id: '1', name: 'Project A', status: 'IN_PROGRESS' } } }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WorkTimeCreationDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
