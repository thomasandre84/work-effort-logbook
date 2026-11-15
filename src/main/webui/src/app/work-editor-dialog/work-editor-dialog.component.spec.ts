import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { WorkEditorDialogComponent } from './work-editor-dialog.component';

describe('WorkEditorDialogComponent', () => {
  let component: WorkEditorDialogComponent;
  let fixture: ComponentFixture<WorkEditorDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WorkEditorDialogComponent],
      providers: [
        provideNoopAnimations(),
        { provide: MatDialogRef, useValue: jasmine.createSpyObj('MatDialogRef', ['close']) },
        { provide: MAT_DIALOG_DATA, useValue: { work: { id: '1', name: 'Project A', status: 'IN_PROGRESS' }, status: ['IN_PROGRESS', 'PAUSED'] } }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WorkEditorDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
