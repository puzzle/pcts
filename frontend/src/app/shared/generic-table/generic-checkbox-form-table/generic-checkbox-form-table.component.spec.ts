import { ComponentFixture, TestBed } from '@angular/core/testing';
import { GenericCheckboxFormTableComponent } from './generic-checkbox-form-table.component';
import { degreeCalculation1, degreeCalculation2 } from '../../test/test-data';
import { Relevancy } from '../../../features/calculations/relevancy.enum';
import { GenCol, GenericTableDataSource } from '../generic-table-data-source';
import { DegreeCalculationModel } from '../../../features/calculations/degree-calculation/degree-calculation.dto';
import { toDegreeCalculationModel } from '../../../features/calculations/degree-calculation/degree-calculation-mapper';

describe('GenericCheckboxFormTableComponent', () => {
  let component: GenericCheckboxFormTableComponent<DegreeCalculationModel>;
  let fixture: ComponentFixture<GenericCheckboxFormTableComponent<DegreeCalculationModel>>;

  const degreeCalculations = [toDegreeCalculationModel(degreeCalculation1),
    toDegreeCalculationModel(degreeCalculation2)] as DegreeCalculationModel[];

  const getTableData = () => new GenericTableDataSource(getColumns())
    .withLimit(10)
    .withDetailViewLink();

  const getColumns = (): GenCol<DegreeCalculationModel>[] => [
    GenCol.fromCalculated('name', (d: DegreeCalculationModel) => d.degree.name),
    GenCol.fromCalculated('highlyRelevant', () => {}),
    GenCol.fromCalculated('limitedRelevant', () => {}),
    GenCol.fromCalculated('littleRelevant', () => {}),
    GenCol.fromCalculated('points', (e: DegreeCalculationModel) => 0),
    GenCol.fromCalculated('errorCol', () => {})
  ];

  beforeEach(async() => {
    await TestBed.configureTestingModule({
      imports: [GenericCheckboxFormTableComponent]
    })
      .compileComponents();

    fixture = TestBed.createComponent<GenericCheckboxFormTableComponent<DegreeCalculationModel>>(GenericCheckboxFormTableComponent);

    fixture.componentRef.setInput('value', degreeCalculations);
    fixture.componentRef.setInput('table', getTableData());

    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component)
      .toBeTruthy();
  });

  it('should return true when the row relevancy is checked', () => {
    const row = toDegreeCalculationModel(degreeCalculation1);
    row.relevancies[Relevancy.POORLY].checked = true;

    component.value.set([row]);
    fixture.detectChanges();

    expect(component.shouldBeChecked(row, Relevancy.POORLY))
      .toBeTruthy();
  });

  it('should return false when the row is missing', () => {
    const row = toDegreeCalculationModel(degreeCalculation1);

    component.value.set([]);
    fixture.detectChanges();

    expect(component.shouldBeChecked(row, Relevancy.POORLY))
      .toBeFalsy();
  });

  it('should return false when the row is found but unchecked', () => {
    const row = toDegreeCalculationModel(degreeCalculation1);
    row.relevancies[Relevancy.POORLY].checked = false;

    component.value.set([row]);
    fixture.detectChanges();

    expect(component.shouldBeChecked(row, Relevancy.POORLY))
      .toBeFalsy();
  });

  it('should return the correct weight field for the given row and column', () => {
    const row = toDegreeCalculationModel(degreeCalculation1);

    component.value.set([row]);
    fixture.detectChanges();

    const field = component.getRelevancyField(row, Relevancy.POORLY);

    expect(field)
      .toBeDefined();
    expect(field()
      .value())
      .toBe(row.relevancies[Relevancy.POORLY].weight);
  });

  it('should throw an error when row is missing', () => {
    const row1 = toDegreeCalculationModel(degreeCalculation1);

    component.value.set([row1]);
    fixture.detectChanges();

    const unknownRow = toDegreeCalculationModel(degreeCalculation2);

    expect(() => component.getRelevancyField(unknownRow, Relevancy.POORLY))
      .toThrow();
  });

  it('should change rows when calling updateInputFields', () => {
    const row1 = toDegreeCalculationModel(degreeCalculation1);
    component.value.set([row1]);

    fixture.detectChanges();

    component.updateInputFields(row1, Relevancy.POORLY);

    expect(component.value()[0].relevancies[Relevancy.POORLY].checked).not.toEqual(row1.relevancies[Relevancy.POORLY].checked);
  });

  describe('autofill weights on checkbox change', () => {
    const createUncheckedRow = (): DegreeCalculationModel => {
      const row = toDegreeCalculationModel(degreeCalculation1);
      Object.values(Relevancy)
        .forEach((relevancy) => {
          row.relevancies[relevancy] = { checked: false,
            weight: 0 };
        });
      return row;
    };

    const setSingleRow = (row: DegreeCalculationModel): void => {
      component.value.set([row]);
      fixture.detectChanges();
    };

    it('should autofill weight to 100 when 1 checkbox is checked', () => {
      const row = createUncheckedRow();
      setSingleRow(row);

      component.updateInputFields(component.value()[0], Relevancy.STRONGLY);

      const { relevancies } = component.value()[0];
      expect(relevancies[Relevancy.STRONGLY])
        .toEqual({ checked: true,
          weight: 100 });
      expect(relevancies[Relevancy.NORMAL])
        .toEqual({ checked: false,
          weight: 0 });
      expect(relevancies[Relevancy.POORLY])
        .toEqual({ checked: false,
          weight: 0 });
    });

    it('should autofill weights to 50/50 when 2 checkboxes are checked', () => {
      const row = createUncheckedRow();
      setSingleRow(row);

      component.updateInputFields(component.value()[0], Relevancy.STRONGLY);
      component.updateInputFields(component.value()[0], Relevancy.POORLY);

      const { relevancies } = component.value()[0];
      expect(relevancies[Relevancy.STRONGLY])
        .toEqual({ checked: true,
          weight: 50 });
      expect(relevancies[Relevancy.NORMAL])
        .toEqual({ checked: false,
          weight: 0 });
      expect(relevancies[Relevancy.POORLY])
        .toEqual({ checked: true,
          weight: 50 });
    });

    it('should set all weights to 0 when all 3 checkboxes are checked', () => {
      const row = createUncheckedRow();
      setSingleRow(row);

      component.updateInputFields(component.value()[0], Relevancy.STRONGLY);
      component.updateInputFields(component.value()[0], Relevancy.NORMAL);
      component.updateInputFields(component.value()[0], Relevancy.POORLY);

      const { relevancies } = component.value()[0];
      expect(relevancies[Relevancy.STRONGLY])
        .toEqual({ checked: true,
          weight: 0 });
      expect(relevancies[Relevancy.NORMAL])
        .toEqual({ checked: true,
          weight: 0 });
      expect(relevancies[Relevancy.POORLY])
        .toEqual({ checked: true,
          weight: 0 });
    });

    it('should recalculate weights to 50/50 when unchecking from 3 to 2 checkboxes', () => {
      const row = createUncheckedRow();
      row.relevancies[Relevancy.STRONGLY] = { checked: true,
        weight: 20 };
      row.relevancies[Relevancy.NORMAL] = { checked: true,
        weight: 30 };
      row.relevancies[Relevancy.POORLY] = { checked: true,
        weight: 50 };
      setSingleRow(row);

      component.updateInputFields(component.value()[0], Relevancy.NORMAL);

      const { relevancies } = component.value()[0];
      expect(relevancies[Relevancy.STRONGLY])
        .toEqual({ checked: true,
          weight: 50 });
      expect(relevancies[Relevancy.NORMAL])
        .toEqual({ checked: false,
          weight: 0 });
      expect(relevancies[Relevancy.POORLY])
        .toEqual({ checked: true,
          weight: 50 });
    });

    it('should recalculate weight to 100 when unchecking from 2 to 1 checkbox', () => {
      const row = createUncheckedRow();
      row.relevancies[Relevancy.STRONGLY] = { checked: true,
        weight: 50 };
      row.relevancies[Relevancy.POORLY] = { checked: true,
        weight: 50 };
      setSingleRow(row);

      component.updateInputFields(component.value()[0], Relevancy.POORLY);

      const { relevancies } = component.value()[0];
      expect(relevancies[Relevancy.STRONGLY])
        .toEqual({ checked: true,
          weight: 100 });
      expect(relevancies[Relevancy.NORMAL])
        .toEqual({ checked: false,
          weight: 0 });
      expect(relevancies[Relevancy.POORLY])
        .toEqual({ checked: false,
          weight: 0 });
    });

    it('should reset all weights to 0 when unchecking the last checkbox', () => {
      const row = createUncheckedRow();
      row.relevancies[Relevancy.STRONGLY] = { checked: true,
        weight: 100 };
      setSingleRow(row);

      component.updateInputFields(component.value()[0], Relevancy.STRONGLY);

      const { relevancies } = component.value()[0];
      expect(relevancies[Relevancy.STRONGLY])
        .toEqual({ checked: false,
          weight: 0 });
      expect(relevancies[Relevancy.NORMAL])
        .toEqual({ checked: false,
          weight: 0 });
      expect(relevancies[Relevancy.POORLY])
        .toEqual({ checked: false,
          weight: 0 });
    });
  });
});
