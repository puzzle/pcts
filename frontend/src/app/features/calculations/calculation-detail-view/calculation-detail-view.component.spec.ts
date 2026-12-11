import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CalculationDetailViewComponent } from './calculation-detail-view.component';
import { provideTranslateService } from '@ngx-translate/core';
import { calculationModel1 } from '../../../shared/test/test-data';
import { CalculationService } from '../calculation.service';
import { ActivatedRoute, Router } from '@angular/router';
import { CalculationState } from '../calculation-state.enum';
import { DatePipe } from '@angular/common';
import { of, throwError } from 'rxjs';
import { signal, WritableSignal } from '@angular/core';
import { form, validate } from '@angular/forms/signals';
import { CalculationModel } from '../calculationDto';

describe('CalculationDetailViewComponent', () => {
  let component: CalculationDetailViewComponent;
  let fixture: ComponentFixture<CalculationDetailViewComponent>;

  let calculationServiceMock: Partial<CalculationService>;
  let routerMock: any;
  let routeMock: any;

  const cloneCalculation = (overrides: Partial<CalculationModel> = {}): CalculationModel => ({
    ...JSON.parse(JSON.stringify(calculationModel1)),
    ...overrides
  });

  beforeEach(async() => {
    calculationServiceMock = {
      updateCalculation: jest.fn()
        .mockReturnValue(of({})),
      addCalculation: jest.fn()
        .mockReturnValue(of({})),
      deleteCalculation: jest.fn()
        .mockReturnValue(of(void 0))
    };

    routerMock = {
      navigate: jest.fn()
    };

    routeMock = {} as unknown as ActivatedRoute;

    await TestBed.configureTestingModule({
      imports: [CalculationDetailViewComponent],
      providers: [
        { provide: CalculationService,
          useValue: calculationServiceMock },
        { provide: Router,
          useValue: routerMock },
        { provide: ActivatedRoute,
          useValue: routeMock },
        provideTranslateService(),
        DatePipe
      ]
    })
      .compileComponents();

    fixture = TestBed.createComponent(CalculationDetailViewComponent);
    fixture.componentRef.setInput('calculation', cloneCalculation());
    fixture.componentRef.setInput('isCreate', true);
    component = fixture.componentInstance;

    fixture.detectChanges();
    await fixture.whenStable();
  });

  describe('Initialization & Basics', () => {
    it('should create', () => {
      expect(component)
        .toBeTruthy();
    });
  });

  describe('Routing', () => {
    it('should navigate to member CV when routeToCV is called', () => {
      component.routeToCV();

      expect(routerMock.navigate)
        .toHaveBeenCalledWith(['member',
          calculationModel1.member.id]);
    });
  });

  describe('State (isState)', () => {
    it('should return true if calculation state matches the given state', () => {
      fixture.componentRef.setInput('calculation', cloneCalculation({ state: CalculationState.ARCHIVED }));
      fixture.detectChanges();

      expect(component.isState(CalculationState.ARCHIVED))
        .toBe(true);
    });

    it('should return false if calculation state does not match the given state', () => {
      fixture.componentRef.setInput('calculation', cloneCalculation({ state: CalculationState.DRAFT }));
      fixture.detectChanges();

      expect(component.isState(CalculationState.ARCHIVED))
        .toBe(false);
    });
  });

  describe('Delete Button State (isDeleteButtonDisabled)', () => {
    it('should return false when calculation state is DRAFT', () => {
      fixture.componentRef.setInput('calculation', cloneCalculation({ state: CalculationState.DRAFT }));
      fixture.detectChanges();

      expect(component.isDeleteButtonDisabled())
        .toBe(false);
    });

    it('should return true when calculation state is not DRAFT', () => {
      fixture.componentRef.setInput('calculation', cloneCalculation({ state: CalculationState.ARCHIVED }));
      fixture.detectChanges();

      expect(component.isDeleteButtonDisabled())
        .toBe(true);
    });
  });

  describe('Deleting Calculation (deleteCalculation)', () => {
    it('should delete calculation and navigate to member CV', () => {
      const calc = cloneCalculation();
      fixture.componentRef.setInput('calculation', calc);
      fixture.detectChanges();

      component.deleteCalculation();

      expect(calculationServiceMock.deleteCalculation)
        .toHaveBeenCalledWith(calc.id);
      expect(routerMock.navigate)
        .toHaveBeenCalledWith(['member',
          calc.member.id]);
    });
  });

  describe('Saving Form (save)', () => {
    it('should update calculation if form is valid and is in update mode', async() => {
      const newCalc = cloneCalculation();
      fixture.componentRef.setInput('calculation', newCalc);
      fixture.componentRef.setInput('isCreate', false);
      fixture.detectChanges();

      const formModel = signal(newCalc);
      const fieldTree = TestBed.runInInjectionContext(() => form(formModel));

      component.save(fieldTree);
      await fixture.whenStable();

      expect(calculationServiceMock.updateCalculation)
        .toHaveBeenCalledWith(newCalc.id, formModel());
      expect(routerMock.navigate)
        .toHaveBeenCalledWith(['member',
          newCalc.member.id]);
    });

    it('should add calculation if form is valid and in add mode', async() => {
      const newCalc = cloneCalculation();
      fixture.componentRef.setInput('calculation', newCalc);
      fixture.detectChanges();

      const formModel: WritableSignal<CalculationModel> = signal(newCalc);
      const fieldTree = TestBed.runInInjectionContext(() => form(formModel));

      component.save(fieldTree);
      await fixture.whenStable();

      expect(calculationServiceMock.addCalculation)
        .toHaveBeenCalledWith(formModel());
      expect(routerMock.navigate)
        .toHaveBeenCalledWith(['member',
          newCalc.member.id]);
    });

    it('should not call service if form is invalid', async() => {
      const formModel = signal(cloneCalculation());
      const fieldTree = TestBed.runInInjectionContext(() => form(formModel, (schema) => {
        validate(schema.points, () => ({ kind: 'invalid' }));
      }));

      await component.save(fieldTree);
      await fixture.whenStable();

      expect(calculationServiceMock.updateCalculation).not.toHaveBeenCalled();
      expect(calculationServiceMock.addCalculation).not.toHaveBeenCalled();
      expect(fieldTree()
        .touched())
        .toBe(true);
    });

    it('should not navigate and should finish submitting if save fails', async() => {
      (calculationServiceMock.addCalculation as jest.Mock).mockReturnValue(throwError(() => new Error('Save failed')));

      const formModel = signal(cloneCalculation());
      const fieldTree = TestBed.runInInjectionContext(() => form(formModel));

      await component.save(fieldTree);
      await fixture.whenStable();

      expect(routerMock.navigate).not.toHaveBeenCalled();
      expect(fieldTree()
        .submitting())
        .toBe(false);
    });
  });
});
