import { formatDateLocale } from '../format/date-format';

export const removeTimeZone = (date: Date): Date => {
  return new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()));
};

export const formatRange = (start: Date, end: Date | null, today: string): string => {
  const s = formatDateLocale(start);
  const e = end ? formatDateLocale(end) : today;
  return `${s} - ${e}`;
};
