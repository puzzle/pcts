import {
  Component,
  computed,
  contentChild,
  contentChildren,
  effect,
  inject,
  Injector,
  input,
  output,
  runInInjectionContext,
  signal,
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
  MatTable,
  MatTableDataSource
} from '@angular/material/table';
import { MatSort, MatSortHeader } from '@angular/material/sort';
import { ScopedTranslationPipe } from '../pipes/scoped-translation-pipe';
import { camelToSnake } from '../utils/case-formatter';
import { GenCol, TableConfig } from './table-config';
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

  config = input.required<TableConfig<T, F>>();

  data = input.required<T[]>();

  filter = input<F | null>(null);

  isExpanded = signal(false);

  private readonly filteredData = computed(() => {
    const entries = this.data();
    const currentFilter = this.filter();
    const predicates = this.config().filterPredicates;

    if (currentFilter == null || predicates.length === 0) {
      return entries;
    }

    return entries.filter((item) => predicates.every((predicate) => predicate(item, currentFilter)));
  });

  areEntriesCut = computed(() => {
    const limit = this.config().limit;
    return limit !== undefined && this.filteredData().length > limit;
  });

  private readonly displayedData = computed(() => {
    const entries = this.filteredData();
    if (this.areEntriesCut() && !this.isExpanded()) {
      return entries.slice(0, this.config().limit);
    }
    return entries;
  });

  protected readonly matDataSource = new MatTableDataSource<T>();

  entrySelected = output<T>();

  rowDetailTemplate = contentChild(RowDetailTemplateDirective);

  isRowExpansionEnabled = computed(() => Boolean(this.rowDetailTemplate() && this.idAttr()));

  columns = computed(() => this.config().columnDefs);

  columnNames = computed(() => {
    let colNames = this.columns()
      .map((e) => e.columnName);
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
      this.matDataSource.data = this.displayedData();
    });

    effect(() => {
      this.matDataSource.sortingDataAccessor = this.createSortingAccessor(this.columns());
      this.matDataSource.sort = this.sort() ?? null;
    });
  }

  toggleButton() {
    this.isExpanded.update((currentValue) => !currentValue);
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
    }
    return false;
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
