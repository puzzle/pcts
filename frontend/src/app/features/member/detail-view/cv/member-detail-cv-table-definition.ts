import { DegreeOverviewModel } from './degree-overview.model';
import { GenCol, GenericTableDataSource } from '../../../../shared/generic-table/generic-table-data-source';
import { ExperienceOverviewModel } from './experience-overview.model';
import { LeadershipExperienceOverviewModel } from './leadership-experience-overview.model';
import { formatDateLocale } from '../../../../shared/format/date-format';
import { CertificateOverviewModel } from './certificate-overview.model';
import { CalculationState, calculationStateSortingPriority } from '../../../calculations/calculation-state.enum';
import { inject } from '@angular/core';
import { ScopedTranslationService } from '../../../../shared/i18n-prefix.provider';
import { CalculationModel } from '../../../calculations/calculationDto';
import { formatRange } from '../../../../shared/utils/DateHandler';

export const getDegreeTable = (todayLabel: string) => new GenericTableDataSource(getDegreeColumns(todayLabel))
  .withLimit(10)
  .withDetailViewLink();

export const getExperienceTable = (todayLabel: string) => new GenericTableDataSource(getExperienceColumns(todayLabel))
  .withLimit(10)
  .withDetailViewLink();

export const getCertificateTable = () => new GenericTableDataSource(getCertificateColumns())
  .withLimit(10)
  .withDetailViewLink();

export const getLeadershipExperienceTable = () => new GenericTableDataSource(getLeadershipExperienceColumns())
  .withLimit(10)
  .withDetailViewLink();

export const getCalculationTable = () => new GenericTableDataSource(getCalculationColumns())
  .withLimit(10)
  .withDetailViewLink()
  .withSortedBy('state');

const getDegreeColumns = (todayLabel: string): GenCol<DegreeOverviewModel>[] => [GenCol.fromCalculated('dateRange', (e: DegreeOverviewModel) => formatRange(e.startDate, e.endDate, todayLabel))
  .withCustomSortingAccessor((e: DegreeOverviewModel) => new Date(e.startDate)
    .getTime()),
GenCol.fromAttr<DegreeOverviewModel>('name'),
GenCol.fromAttr('degreeTypeName')];

const getExperienceColumns = (todayLabel: string): GenCol<ExperienceOverviewModel>[] => [
  GenCol.fromCalculated('dateRange', (e: ExperienceOverviewModel) => formatRange(e.startDate, e.endDate, todayLabel))
    .withCustomSortingAccessor((e: ExperienceOverviewModel) => new Date(e.startDate)
      .getTime()),
  GenCol.fromCalculated('workName', (e: ExperienceOverviewModel) => `${e.employer}\n${e.name}`),
  GenCol.fromAttr('comment'),
  GenCol.fromAttr<ExperienceOverviewModel>('percent', [(p: number) => `${p} %`]),
  GenCol.fromAttr('experienceTypeName')
];


const getCertificateColumns = (): GenCol<CertificateOverviewModel>[] => [GenCol.fromAttr('completedAt', [(d: Date) => {
  return d ? formatDateLocale(d) : '';
}]),
GenCol.fromAttr('certificateTypeName'),
GenCol.fromAttr('comment')];

const getLeadershipExperienceColumns = (): GenCol<LeadershipExperienceOverviewModel>[] => [GenCol.fromCalculated('leadershipExperienceType', (e: LeadershipExperienceOverviewModel) => {
  return e.leadershipExperienceType ? e.leadershipExperienceType.name : '';
}),
GenCol.fromAttr('comment')];

const getCalculationColumns = (): GenCol<CalculationModel>[] => [
  GenCol.fromCalculated('points', (e: CalculationModel) => {
    return e.points.toFixed(2);
  }),
  GenCol.fromAttr<CalculationModel>('state', [(s: CalculationState) => {
    const scopedTranslationService = inject(ScopedTranslationService);
    return scopedTranslationService.instant(s);
  }])
    .withCustomSortingAccessor((e) => calculationStateSortingPriority[e.state]),
  GenCol.fromAttr('publicizedBy'),
  GenCol.fromAttr('publicationDate', [(d: Date) => {
    return d ? formatDateLocale(d) : '';
  }]),
  GenCol.fromCalculated('three_dot_menu_column', () => {})
];
