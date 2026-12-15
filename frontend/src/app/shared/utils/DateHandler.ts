export const removeTimeZone = (date: Date): Date => {
  return new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()));
};

type ExactKeys<T, ValueType> = {
  [K in keyof T]-?: [T[K]] extends [ValueType]
    ? [ValueType] extends [T[K]]
      ? K
      : never
    : never;
}[keyof T];

type RequiredDateKeys<T> = ExactKeys<T, Date>;
type NullableDateKeys<T> =
  | ExactKeys<T, Date | null> |
  ExactKeys<T, Date | null | undefined>;

export interface DateKeyConfig<T> {
  required?: readonly RequiredDateKeys<T>[];
  nullable?: readonly NullableDateKeys<T>[];
}

function toDate(value: unknown): Date {
  return value instanceof Date ? value : new Date(value as string | number);
}

function toNullableDate(value: unknown): Date | null {
  if (!value) {
    return null;
  }

  const parsedDate = toDate(value);
  return Number.isNaN(parsedDate.getTime()) ? null : parsedDate;
}

// TODO this is going to be refactored in #769
export function parseDates<T extends object>(item: T,
  config: DateKeyConfig<T>): T {
  const result = { ...item };

  for (const key of config.required ?? []) {
    result[key] = toDate(result[key]) as T[typeof key];
  }

  for (const key of config.nullable ?? []) {
    result[key] = toNullableDate(result[key]) as T[typeof key];
  }

  return result;
}
