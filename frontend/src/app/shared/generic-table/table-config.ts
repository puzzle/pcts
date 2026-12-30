type Formatter = (value: any) => any;
type SortAccessor<T> = (model: T) => any;

export class GenCol<T> {
  columnName = '';

  getValue: (model: T) => any = () => {};

  pipes: Formatter[] = [];

  sortingAccessor: SortAccessor<T> = (model: T) => this.getValue(model);

  protected constructor() {}

  public static fromAttr<T>(field: keyof T, pipes: Formatter[] = []): GenCol<T> {
    const genCol = new GenCol<T>();
    genCol.getValue = (model: T) => model[field];
    genCol.columnName = field.toString();
    genCol.pipes = pipes;
    return genCol;
  }

  public static fromCalculated<T>(columnName: string, getValue: (model: T) => any, pipes: Formatter[] = []): GenCol<T> {
    const genCol = new GenCol<T>();
    genCol.getValue = getValue;
    genCol.columnName = columnName;
    genCol.pipes = pipes;
    return genCol;
  }

  public withCustomSortingAccessor(sortValue: SortAccessor<T>) {
    this.sortingAccessor = sortValue;
    return this;
  }
}

export class TableConfig<T, F = unknown> {
  readonly filterPredicates: ((data: T, filter: F) => boolean)[] = [];

  limit?: number;

  shouldLink = false;

  sortedBy: string;

  constructor(public readonly columnDefs: GenCol<T>[]) {
    this.sortedBy = columnDefs[0]?.columnName ?? '';
  }

  public withLimit(limit: number) {
    this.limit = limit;
    return this;
  }

  public addFilterPredicate(predicate: (data: T, filter: F) => boolean) {
    this.filterPredicates.push(predicate);
    return this;
  }

  public withDetailViewLink(shouldLink = true) {
    this.shouldLink = shouldLink;
    return this;
  }

  public withSortedBy(sortedBy: string) {
    this.sortedBy = sortedBy;
    return this;
  }

  public applyFilter(data: T[], filter: F | null): T[] {
    if (filter == null || this.filterPredicates.length === 0) {
      return data;
    }

    return data.filter((item) => this.filterPredicates.every((predicate) => predicate(item, filter)));
  }
}
