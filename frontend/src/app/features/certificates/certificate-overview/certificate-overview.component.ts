import { Component, computed, effect, inject, input } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatIcon } from '@angular/material/icon';
import { debounceTime } from 'rxjs/operators';
import { GenericTableComponent } from '../../../shared/generic-table/generic-table.component';
import { TypedTemplateDirective } from '../../../shared/generic-table/type-template/typed-template.directive';
import { RowDetailTemplateDirective } from '../../../shared/generic-table/rowDetailTemplate.directive';
import { ColumnTemplateDirective } from '../../../shared/generic-table/column-template/column-template.directive';
import { ScopedTranslationPipe } from '../../../shared/pipes/scoped-translation-pipe';
import { CertificateDetailViewComponent } from './certificate-detail-view/certificate-detail-view.component';
import { CertificateTypeModel } from '../certificate-type/certificate-type.model';
import { CertificateTypeTagsComponent } from '../certificate-type-tags/certificate-type-tags.component';
import { ActivatedRoute, Router } from '@angular/router';
import { filterMultipleFields } from '../../../shared/utils/typeFilter';
import { CertificateFilter } from './certificateFilter';
import { MatOption, MatSelect, MatSelectTrigger } from '@angular/material/select';
import { MatChipGrid, MatChipRemove, MatChipRow } from '@angular/material/chips';
import { merge } from 'rxjs';
import { InfoIconComponent } from '../../../shared/icon-tooltip/info-icon/info-icon.component';
import { GenCol, TableConfig } from '../../../shared/generic-table/table-config';

const getCertificateOverviewTable = () => new TableConfig<CertificateTypeModel, CertificateFilter>(getCertificateOverviewColumns())
  .withDetailViewLink()
  .addFilterPredicate((cert: CertificateTypeModel, filter: CertificateFilter) => {
    const textSearch = filter.textSearch;
    return filterMultipleFields(cert, textSearch, ['name',
      'publisher',
      'points']);
  })
  .addFilterPredicate((cert: CertificateTypeModel, filter: CertificateFilter) => {
    if (filter.tags?.length === 0) {
      return true;
    }

    return filter.tags?.some((tag) => cert.tags.includes(tag)) ?? false;
  });

const getCertificateOverviewColumns = (): GenCol<CertificateTypeModel>[] => [
  GenCol.fromAttr('name'),
  GenCol.fromAttr('publisher'),
  GenCol.fromAttr('points'),
  GenCol.fromAttr('tags')
];

@Component({
  imports: [
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatIcon,
    GenericTableComponent,
    TypedTemplateDirective,
    RowDetailTemplateDirective,
    ColumnTemplateDirective,
    ScopedTranslationPipe,
    CertificateDetailViewComponent,
    CertificateTypeTagsComponent,
    InfoIconComponent,
    CertificateTypeTagsComponent,
    MatSelect,
    MatSelectTrigger,
    MatOption,
    MatChipGrid,
    MatChipRow,
    MatChipRemove,
    MatSelect
  ],
  selector: 'app-certificate',
  templateUrl: './certificate-overview.component.html'
})
export class CertificateOverviewComponent {
  private readonly router = inject(Router);

  private readonly route = inject(ActivatedRoute);

  certificates = input.required<CertificateTypeModel[]>();

  filter = input.required<CertificateFilter>();

  tableConfig = getCertificateOverviewTable();

  filterFormGroup = new FormGroup({
    textSearch: new FormControl<string>(''),
    tags: new FormControl<string[] | null>([])
  });

  effectiveFilter = computed<CertificateFilter>(() => {
    const currentSearch = this.filter();
    return {
      ...currentSearch,
      tags: this.getIntersection(currentSearch.tags, this.tags())
    };
  });

  tags = computed(() => {
    const allUniqueTags = this.getAllUniqueTags(this.certificates());

    return this.sortArrayAlphabetically(allUniqueTags);
  });

  constructor() {
    effect(() => {
      const currentSearch = this.effectiveFilter();

      if (this.filterFormGroup.controls.textSearch.value !== currentSearch.textSearch) {
        this.filterFormGroup.setValue(currentSearch, { emitEvent: false });
      }
    });

    merge(this.filterFormGroup.controls.textSearch.valueChanges.pipe(debounceTime(300)), this.filterFormGroup.controls.tags.valueChanges)
      .subscribe(() => {
        this.updateUrl(this.filterFormGroup.getRawValue());
      });

    // We only want to debounce time on the Search field. The tag filer should be instant
    merge(this.filterFormGroup.controls.textSearch.valueChanges.pipe(debounceTime(300)), this.filterFormGroup.controls.tags.valueChanges)
      .subscribe(() => {
        this.updateUrl(this.filterFormGroup.getRawValue());
      });
  }

  protected removeTag(tag: string): void {
    const selectedTags = this.filterFormGroup.controls.tags.value;

    this.filterFormGroup.controls.tags.setValue(selectedTags?.filter((selectedTag) => selectedTag !== tag) || []);
  }

  private updateUrl(filter: Partial<CertificateFilter>): void {
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: {
        textSearch: filter.textSearch?.trim() || null,
        tag: filter.tags
      },
      queryParamsHandling: 'merge',
      replaceUrl: true
    });
  }

  private sortArrayAlphabetically(array: string[]) {
    return array.sort((a, b) => a.localeCompare(b));
  }

  private getAllUniqueTags(certificates: CertificateTypeModel[]) {
    const allTags = certificates
      .flatMap((cert) => cert.tags);

    return [...new Set(allTags)];
  }

  private getIntersection(array: string[] | null, baseArray: string[]) {
    return array?.filter((element) => baseArray.includes(element)) ?? null;
  }
}
