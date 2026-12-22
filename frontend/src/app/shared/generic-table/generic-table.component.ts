import {
  Component,
  computed, contentChild,
  contentChildren,
  effect, inject, Injector,
  input, output, runInInjectionContext, signal,
  TemplateRef,
  viewChild
} from '@angular/core';
import {
  MatCell,
  MatCellDef,
  MatColumnDef,
  MatHeaderCell,
  MatHeaderCellDef,
  MatHeaderRow,
  MatHeaderRowDef,
  MatNoDataRow,
  MatRow,
  MatRowDef,
  MatTable
} from '@angular/material/table';
import { MatSort, MatSortHeader } from '@angular/material/sort';
import { ScopedTranslationPipe } from '../pipes/scoped-translation-pipe';
import { camelToSnake } from '../utils/case-formatter';
import { GenCol, GenericTableDataSource } from './generic-table-data-source';
import { NgTemplateOutlet } from '@angular/common';
import { ColumnTemplateDirective } from './column-template/column-template.directive';
import { TranslationScopeDirective } from '../translation-scope/translation-scope.directive';
import { RowDetailTemplateDirective } from './rowDetailTemplate.directive';
import { MatIconButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';

@Component({
  selector: 'app-generic-table',
  imports: [
    MatCell,
    MatCellDef,
    MatColumnDef,
    MatHeaderCell,
    MatHeaderRow,
    MatHeaderRowDef,
    MatRow,
    MatRowDef,
    MatSort,
    MatSortHeader,
    MatTable,
    ScopedTranslationPipe,
    MatHeaderCellDef,
    MatNoDataRow,
    NgTemplateOutlet,
    TranslationScopeDirective,
    MatIconButton,
    MatIcon
  ],
  templateUrl: './generic-table.component.html',
  standalone: true,
  styleUrl: './generic-table.component.scss'
})
export class GenericTableComponent<T extends object, K extends keyof T = keyof T, F = unknown> {
  injector = inject(Injector);

  idAttr = input<K>();

  crudBasePath = input<string>('');

  disableSorting = input(false);

  dataSource = input.required<GenericTableDataSource<T, F>>();

  data = computed(() => this.dataSource().data);

  isExpanded = signal(false);

  areEntriesCut = computed(() => this.dataSource()
    .hasMoreEntriesToDisplay());

  entrySelected = output<T>();

  rowDetailTemplate = contentChild(RowDetailTemplateDirective);

  isRowExpansionEnabled = computed(() => !!this.rowDetailTemplate() && this.idAttr());

  columns = computed(() => this.dataSource().columnDefs);

  columnNames = computed(() => {
    let colNames = this.dataSource().columnDefs.map((e) => e.columnName);
    if (this.isRowExpansionEnabled()) {
      colNames = ['expand',
        ...colNames];
    }

    return colNames;
  });

  trackRow = (index: number, row: T): unknown => {
    const idKey = this.idAttr();
    return idKey ? row[idKey] : row;
  };

  sort = viewChild(MatSort);

  customTemplates = contentChildren(ColumnTemplateDirective);

  expandedElementIds: T[K][] = [];

  /*
   * 2. Create a Signal Map for O(1) lookup in the template
   * This prevents looping through the array for every single cell
   */
  templateMap = computed(() => {
    const map = new Map<string, TemplateRef<any>>();
    this.customTemplates()
      .forEach((dir) => {
        map.set(dir.columnName(), dir.template);
      });
    return map;
  });


  constructor() {
    effect(() => {
      this.dataSource().sortingDataAccessor = this.createSortingAccessor(this.columns());
      this.dataSource().sort = this.sort();
    });
  }

  toggleButton() {
    this.isExpanded.update((currentValue) => !currentValue);
    this.dataSource()
      .toggleIgnoreLimit();
  }


  createSortingAccessor(columns: GenCol<T>[]) {
    return (data: T, sortHeaderId: string) => {
      const col = columns.find((c) => c.columnName === sortHeaderId)!;

      const raw = col.sortingAccessor(data);

      if (raw instanceof Date) {
        return raw.getTime();
      }

      if (typeof raw === 'number') {
        return raw;
      }

      if (typeof raw === 'string') {
        if (raw.trim() !== '' && !Number.isNaN(Number(raw))) {
          return Number(raw);
        }
      }

      return String(raw ?? '')
        .toLowerCase();
    };
  }

  getFieldI18nKey(col: GenCol<T>) {
    return camelToSnake(col.columnName);
  }

  protected getDisplayValue(col: GenCol<T>, entity: T): string {
    let value = col.getValue(entity) ?? '';
    runInInjectionContext(this.injector, () => {
      col.pipes.forEach((formatter) => {
        value = formatter(value);
      });
    });

    return value;
  }

  protected getRouterLink(entity: T) {
    const idAttr = this.idAttr();
    if (!idAttr) {
      return undefined;
    }
    return [this.crudBasePath(),
      entity[idAttr]].filter(Boolean)
      .join('/');
  }

  isRowExpanded(entity: T): boolean {
    const idAttr = this.idAttr();
    if (idAttr) {
      return this.expandedElementIds.includes(entity[idAttr]);
    } else {
      return false;
    }
  }

  toggleRowExpansion(entity: T): void {
    const idAttr = this.idAttr();

    if (idAttr) {
      const entityId = entity[idAttr];

      if (this.isRowExpanded(entity)) {
        this.expandedElementIds = this.expandedElementIds.filter((e) => e !== entityId);
      } else {
        this.expandedElementIds = [...this.expandedElementIds,
          entityId];
      }
    }
  }
}
