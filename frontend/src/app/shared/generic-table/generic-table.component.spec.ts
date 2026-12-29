import { Component, viewChild } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { GenericTableComponent } from './generic-table.component';
import { GenCol, TableConfig } from './table-config';
import { RowDetailTemplateDirective } from './rowDetailTemplate.directive';
import { DegreeOverviewModel } from '../../features/member/detail-view/cv/degree-overview.model';
import { degreeOverviewList } from '../test/test-data';
import { TranslateService } from '@ngx-translate/core';

@Component({
  standalone: true,
  imports: [GenericTableComponent,
    RowDetailTemplateDirective],
  template: `
    <app-generic-table [config]="config" [data]="data" [idAttr]="idAttr">
      @if (withDetail) {
        <ng-template [appExpandableRow]="config" let-row>{{ row.name }}</ng-template>
      }
    </app-generic-table>
  `
})
class TableHostComponent {
  table = viewChild.required(GenericTableComponent<DegreeOverviewModel>);

  config!: TableConfig<DegreeOverviewModel>;

  data: DegreeOverviewModel[] = [];

  idAttr?: keyof DegreeOverviewModel = 'id';

  withDetail = true;
}

describe('GenericTableComponent', () => {
  let component: GenericTableComponent<DegreeOverviewModel>;
  let fixture: ComponentFixture<GenericTableComponent<DegreeOverviewModel>>;
  let config: TableConfig<DegreeOverviewModel>;
  let columns: GenCol<DegreeOverviewModel>[];

  beforeEach(async() => {
    await TestBed.configureTestingModule({
      imports: [GenericTableComponent,
        TableHostComponent],
      providers: [{ provide: TranslateService,
        useValue: {
          instant: (key: string) => key
        } }]
    })
      .compileComponents();

    fixture = TestBed.createComponent(GenericTableComponent<DegreeOverviewModel>);
    component = fixture.componentInstance;

    columns = [
      GenCol.fromAttr<DegreeOverviewModel>('name'),
      GenCol.fromAttr<DegreeOverviewModel>('degreeTypeName'),
      GenCol.fromAttr<DegreeOverviewModel>('startDate'),
      GenCol.fromAttr<DegreeOverviewModel>('id')
    ];

    config = new TableConfig<DegreeOverviewModel>(columns);

    fixture.componentRef.setInput('config', config);
    fixture.componentRef.setInput('data', degreeOverviewList);
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component)
      .toBeTruthy();
  });

  it('should initialize columns and columnNames from the provided config', () => {
    expect(component.columns().length)
      .toBe(4);
    expect(component.columnNames())
      .toContain('degreeTypeName');
    expect(component['matDataSource'].data.length)
      .toBe(3);
  });

  describe('Sorting Logic (Effect)', () => {
    it('should assign the sortingAccessor to the matDataSource via effect', () => {
      expect(component['matDataSource'].sortingDataAccessor)
        .toBeTruthy();
      expect(component['matDataSource'].sort)
        .toBeTruthy();
    });

    it('should correctly sort Date objects using the accessor', () => {
      const accessor = component['matDataSource'].sortingDataAccessor;
      const row = degreeOverviewList[0];

      const dateResult = accessor(row, 'startDate');

      expect(typeof dateResult)
        .toBe('number');
      expect(dateResult)
        .toBe(new Date('2015-09-01')
          .getTime());
    });

    it('should correctly sort Strings (case-insensitive)', () => {
      const accessor = component['matDataSource'].sortingDataAccessor;
      const row = degreeOverviewList[0];

      const stringResult = accessor(row, 'name');
      expect(stringResult)
        .toBe('bachelor of science in computer science');
    });
  });

  describe('Display and Formatting', () => {
    it('should retrieve values correctly using getDisplayValue', () => {
      const col = config.columnDefs.find((c) => c.columnName === 'name')!;
      const row = degreeOverviewList[1];

      const val = component['getDisplayValue'](col, row);

      expect(val)
        .toBe('Master of Artificial Intelligence');
    });
  });

  describe('Interactions (Expansion & Filtering)', () => {
    it('should toggle expansion state', () => {
      expect(component.isExpanded())
        .toBe(false);

      component.toggleButton();

      expect(component.isExpanded())
        .toBe(true);
    });

    it('should detect if filter is applied', () => {
      expect(component.areEntriesCut())
        .toBe(false);

      fixture.componentRef.setInput('config', new TableConfig(columns)
        .withLimit(1));
      fixture.detectChanges();

      expect(component.areEntriesCut())
        .toBe(true);

      fixture.componentRef.setInput('config', config);
      fixture.detectChanges();

      expect(component.areEntriesCut())
        .toBe(false);
    });

    describe('Router Integration', () => {
      it('should generate valid router link using idAttr', () => {
        fixture.componentRef.setInput('idAttr', 'id');
        fixture.componentRef.setInput('crudBasePath', 'degrees');
        fixture.detectChanges();

        const row = degreeOverviewList[2];

        const link = (component as any).getRouterLink(row);

        expect(link)
          .toBe('degrees/3');
      });

      it('should return undefined if idAttr is not provided', () => {
        fixture.componentRef.setInput('idAttr', undefined);
        fixture.detectChanges();

        const row = degreeOverviewList[0];
        const link = (component as any).getRouterLink(row);

        expect(link)
          .toBeUndefined();
      });
    });

    describe('Expandable Rows', () => {
      it('should add expand colum to columnNames when rowDetailTemplate is present', () => {
        const hostFixture = TestBed.createComponent(TableHostComponent);
        hostFixture.componentInstance.config = config;
        hostFixture.componentInstance.data = degreeOverviewList;
        hostFixture.componentInstance.idAttr = 'id';
        hostFixture.componentInstance.withDetail = true;
        hostFixture.detectChanges();

        expect(hostFixture.componentInstance.table()
          .columnNames())
          .toContain('expand');
      });

      it('should not add expand colum to columnNames when rowDetailTemplate is missing', () => {
        const hostFixture = TestBed.createComponent(TableHostComponent);
        hostFixture.componentInstance.config = config;
        hostFixture.componentInstance.data = degreeOverviewList;
        hostFixture.componentInstance.idAttr = 'id';
        hostFixture.componentInstance.withDetail = false;
        hostFixture.detectChanges();

        expect(hostFixture.componentInstance.table()
          .columnNames()).not.toContain('expand');
      });

      describe('Expansion Toggle Logic', () => {
        beforeEach(() => {
          fixture.componentRef.setInput('idAttr', 'id');
          fixture.detectChanges();
        });
        it('should add element when not already in expandedElements', () => {
          const row = degreeOverviewList[0];

          component.expandedElementIds = [];

          component.toggleRowExpansion(row);

          expect(component.expandedElementIds)
            .toContain(row.id);
        });

        it('should remove element when already in expandedElements', () => {
          const row = degreeOverviewList[0];

          component.expandedElementIds = [row.id];

          component.toggleRowExpansion(row);

          expect(component.expandedElementIds).not.toContain(row.id);
        });
      });
    });
  });
});
