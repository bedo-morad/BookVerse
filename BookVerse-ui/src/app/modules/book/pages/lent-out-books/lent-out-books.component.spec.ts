import { ComponentFixture, TestBed } from '@angular/core/testing';

import { LentOutBooksComponent } from './lent-out-books.component';

describe('LentOutBooksComponent', () => {
  let component: LentOutBooksComponent;
  let fixture: ComponentFixture<LentOutBooksComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LentOutBooksComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(LentOutBooksComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
