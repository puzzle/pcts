import { ComponentFixture, TestBed } from '@angular/core/testing';
import { DeleteButtonComponent } from './delete-button.component';

describe('DeleteButtonComponent', () => {
  let component: DeleteButtonComponent;
  let fixture: ComponentFixture<DeleteButtonComponent>;

  beforeEach(async() => {
    await TestBed.configureTestingModule({
      imports: [DeleteButtonComponent]
    })
      .compileComponents();

    fixture = TestBed.createComponent(DeleteButtonComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component)
      .toBeTruthy();
  });

  it('should have default input values', () => {
    expect(component.disabled())
      .toBe(false);
    expect(component.text())
      .toBeUndefined();
  });

  it('should update disabled input', () => {
    fixture.componentRef.setInput('disabled', true);

    expect(component.disabled())
      .toBe(true);
  });

  it('should update text input', () => {
    fixture.componentRef.setInput('text', 'Löschen');

    expect(component.text())
      .toBe('Löschen');
  });

  it('should emit deleteClicked', () => {
    const emitSpy = jest.fn();
    component.deleteClicked.subscribe(emitSpy);

    component.deleteClicked.emit();

    expect(emitSpy)
      .toHaveBeenCalledTimes(1);
  });
});
