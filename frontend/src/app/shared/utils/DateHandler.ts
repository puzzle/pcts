export const removeTimeZone = (date: Date): Date => {
  return new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()));
};

type RequiredDateKeys<T> = {
  [K in keyof T]-?: null extends T[K] ? never : T[K] extends Date ? K : never;
}[keyof T];

type NullableDateKeys<T> = {
  [K in keyof T]-?: null extends T[K]
    ? [Exclude<T[K], null | undefined>] extends [never]
      ? never
      : Exclude<T[K], null | undefined> extends Date
        ? K
        : never
    : never;
}[keyof T];

// TODO this is going to be refactored in #769
export function parseDates<T extends object>(item: T,
  requiredDateKeys: readonly RequiredDateKeys<T>[],
  nullableDateKeys: readonly NullableDateKeys<T>[] = []): T {
  const result = { ...item };

  for (const key of requiredDateKeys) {
    result[key] = new Date(result[key] as string | number | Date) as T[typeof key];
  }

  for (const key of nullableDateKeys) {
    const value = result[key];

    if (!value) {
      result[key] = null as T[typeof key];
      continue;
    }

    const parsedDate = value instanceof Date ? value : new Date(value as string | number);
    result[key] = (isNaN(parsedDate.getTime()) ? null : parsedDate) as T[typeof key];
  }

  return result;
}
