import { parseDates, removeTimeZone } from './DateHandler';

interface TestModel {
  id: number;
  name: string;
  requiredDate: Date;
  nullableDate: Date | null;
  optionalNullableDate?: Date | null;
  untouchedDate: Date | null;
}

describe('DateHandler', () => {
  describe('removeTimeZone', () => {
    it('should remove timezone offset by converting to UTC midnight', () => {
      const date = new Date('2024-05-10T15:23:00Z');
      const result = removeTimeZone(date);

      expect(result.getUTCFullYear())
        .toBe(2024);
      expect(result.getUTCMonth())
        .toBe(4);
      expect(result.getUTCDate())
        .toBe(10);
      expect(result.getUTCHours())
        .toBe(0);
      expect(result.getUTCMinutes())
        .toBe(0);
      expect(result.getUTCSeconds())
        .toBe(0);
    });

    it('should correctly handle local timezone offsets', () => {
      const date = new Date(
        2024, 0, 5, 23, 59
      );

      const result = removeTimeZone(date);

      expect(result.getUTCFullYear())
        .toBe(2024);
      expect(result.getUTCMonth())
        .toBe(0);
      expect(result.getUTCDate())
        .toBe(5);
      expect(result.getUTCHours())
        .toBe(0);
    });

    it('should preserve year, month, and day values', () => {
      const date = new Date(
        2030, 11, 31, 12, 45
      );
      const result = removeTimeZone(date);

      expect(result.getUTCFullYear())
        .toBe(2030);
      expect(result.getUTCMonth())
        .toBe(11);
      expect(result.getUTCDate())
        .toBe(31);
    });

    it('should return a new Date instance', () => {
      const input = new Date(2023, 5, 1);
      const result = removeTimeZone(input);

      expect(result).not.toBe(input);
      expect(result)
        .toBeInstanceOf(Date);
    });
  });

  describe('parseDates', () => {
    it('should parse ISO date strings for required and nullable fields', () => {
      const rawModel = {
        id: 1,
        name: 'Test',
        requiredDate: '2024-05-10T00:00:00.000Z',
        nullableDate: '2025-08-20T12:30:00.000Z',
        untouchedDate: '2026-01-01T00:00:00.000Z'
      } as unknown as TestModel;

      const result = parseDates(rawModel, {
        required: ['requiredDate'],
        nullable: ['nullableDate']
      });

      expect(result.requiredDate)
        .toBeInstanceOf(Date);
      expect(result.requiredDate.toISOString())
        .toBe('2024-05-10T00:00:00.000Z');

      expect(result.nullableDate)
        .toBeInstanceOf(Date);
      expect(result.nullableDate?.toISOString())
        .toBe('2025-08-20T12:30:00.000Z');
    });

    it('should parse numeric timestamps into Date instances', () => {
      const startTimestamp = Date.UTC(2024, 2, 15);
      const endTimestamp = Date.UTC(2024, 6, 1);

      const rawModel = {
        id: 2,
        name: 'Timestamp',
        requiredDate: startTimestamp,
        nullableDate: endTimestamp,
        untouchedDate: null
      } as unknown as TestModel;

      const result = parseDates(rawModel, {
        required: ['requiredDate'],
        nullable: ['nullableDate']
      });

      expect(result.requiredDate)
        .toBeInstanceOf(Date);
      expect(result.requiredDate.getTime())
        .toBe(startTimestamp);
      expect(result.nullableDate)
        .toBeInstanceOf(Date);
      expect(result.nullableDate?.getTime())
        .toBe(endTimestamp);
    });

    it('should keep existing valid Date instances unchanged', () => {
      const startDate = new Date('2024-01-01T00:00:00.000Z');
      const endDate = new Date('2024-12-31T00:00:00.000Z');

      const model: TestModel = {
        id: 3,
        name: 'Existing Dates',
        requiredDate: startDate,
        nullableDate: endDate,
        untouchedDate: null
      };

      const result = parseDates(model, {
        required: ['requiredDate'],
        nullable: ['nullableDate']
      });

      expect(result.requiredDate)
        .toBe(startDate);
      expect(result.nullableDate)
        .toBe(endDate);
    });

    it('should set nullable date fields to null when value is null, undefined, or empty string', () => {
      const rawModel = {
        id: 4,
        name: 'Empty Nullables',
        requiredDate: '2024-05-10T00:00:00.000Z',
        nullableDate: null,
        optionalNullableDate: undefined,
        untouchedDate: ''
      } as unknown as TestModel;

      const result = parseDates(rawModel, {
        required: ['requiredDate'],
        nullable: ['nullableDate',
          'optionalNullableDate',
          'untouchedDate']
      });

      expect(result.nullableDate)
        .toBeNull();
      expect(result.optionalNullableDate)
        .toBeNull();
      expect(result.untouchedDate)
        .toBeNull();
    });

    it('should set nullable date fields to null instead of Invalid Date for unparseable strings or Invalid Date', () => {
      const rawModel = {
        id: 5,
        name: 'Invalid Nullables',
        requiredDate: '2024-05-10T00:00:00.000Z',
        nullableDate: 'not-a-valid-date',
        untouchedDate: new Date('invalid')
      } as unknown as TestModel;

      const result = parseDates(rawModel, {
        required: ['requiredDate'],
        nullable: ['nullableDate',
          'untouchedDate']
      });

      expect(result.nullableDate)
        .toBeNull();
      expect(result.untouchedDate)
        .toBeNull();
    });

    it('should not mutate the original object and preserve unconfigured properties', () => {
      const rawModel = {
        id: 6,
        name: 'Immutable Check',
        requiredDate: '2024-05-10T00:00:00.000Z',
        nullableDate: '2024-06-10T00:00:00.000Z',
        untouchedDate: '2024-07-10T00:00:00.000Z'
      } as unknown as TestModel;

      const result = parseDates(rawModel, {
        required: ['requiredDate'],
        nullable: ['nullableDate']
      });

      expect(result).not.toBe(rawModel);
      expect(rawModel.requiredDate)
        .toBe('2024-05-10T00:00:00.000Z' as unknown as Date);
      expect(rawModel.nullableDate)
        .toBe('2024-06-10T00:00:00.000Z' as unknown as Date);

      expect(result.id)
        .toBe(6);
      expect(result.name)
        .toBe('Immutable Check');
      expect(result.untouchedDate)
        .toBe('2024-07-10T00:00:00.000Z' as unknown as Date);
    });

    it('should work when only required, only nullable, or neither is provided in config', () => {
      const rawModel = {
        id: 7,
        name: 'Partial Config',
        requiredDate: '2024-05-10T00:00:00.000Z',
        nullableDate: '2024-06-10T00:00:00.000Z',
        untouchedDate: null
      } as unknown as TestModel;

      const onlyRequired = parseDates(rawModel, { required: ['requiredDate'] });
      expect(onlyRequired.requiredDate)
        .toBeInstanceOf(Date);
      expect(onlyRequired.nullableDate)
        .toBe('2024-06-10T00:00:00.000Z' as unknown as Date);

      const onlyNullable = parseDates(rawModel, { nullable: ['nullableDate'] });
      expect(onlyNullable.requiredDate)
        .toBe('2024-05-10T00:00:00.000Z' as unknown as Date);
      expect(onlyNullable.nullableDate)
        .toBeInstanceOf(Date);

      const emptyConfig = parseDates(rawModel, {});
      expect(emptyConfig).not.toBe(rawModel);
      expect(emptyConfig)
        .toEqual(rawModel);
    });
  });
});
