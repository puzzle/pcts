import { Component, computed, effect, input, model, output, Signal, WritableSignal } from '@angular/core';
import { MatCheckbox } from '@angular/material/checkbox';
import { GenericTableComponent } from '../generic-table.component';
import { ScopedTranslationPipe } from '../../pipes/scoped-translation-pipe';
import { Relevancy } from '../../../features/calculations/relevancy.enum';
import {
  applyEach,
  disabled as disableField,
  FieldTree,
  form,
  FormField,
  FormValueControl,
  max,
  min,
  ValidationError
} from '@angular/forms/signals';
import { GenericTableDataSource } from '../generic-table-data-source';
import { ColumnTemplateDirective } from '../column-template/column-template.directive';
import { MatFormField, MatInput, MatLabel } from '@angular/material/input';
import { FormControl, FormGroup, FormsModule, ReactiveFormsModule } from '@angular/forms';
import { RowDetailTemplateDirective } from '../rowDetailTemplate.directive';
import { TypedTemplateDirective } from '../type-template/typed-template.directive';
import { RelevancyType, RelevancyWeightsRow } from './RelevancyWeightsRow';
import { MatIcon } from '@angular/material/icon';
import { InvalidTotalError } from '../error/invalid-total-error';
import { DegreeCalculationModel } from '../../../features/calculations/degree-calculation/degree-calculation.dto';

@Component({
  imports: [
    MatCheckbox,
    GenericTableComponent,
    ScopedTranslationPipe,
    ColumnTemplateDirective,
    MatInput,
    FormsModule,
    ReactiveFormsModule,
    RowDetailTemplateDirective,
    TypedTemplateDirective,
    MatFormField,
    MatLabel,
    FormField,
    MatIcon
  ],
  selector: 'app-generic-checkbox-form-table',
  styleUrl: './generic-checkbox-form-table.component.scss',
  templateUrl: './generic-checkbox-form-table.component.html'
})
export class GenericCheckboxFormTableComponent<T extends RelevancyWeightsRow> implements FormValueControl<T[]> {
  protected readonly Relevancy = Relevancy;

  value = model<T[]>([]);

  table = input.required<GenericTableDataSource<T>>();

  errors = input<readonly ValidationError.WithOptionalFieldTree[]>([]);

  disabled = input<boolean>(false);

  readonly touch = output<void>();

  relevancyForm = new FormGroup({
    comment: new FormControl('')
  });

  constructor() {
    effect(() => {
      const value = this.value();

      if (value) {
        this.table().data = value;
      }
    });
  }

  shouldBeChecked(row: RelevancyWeightsRow, relevancy: Relevancy) {
    for (const entry of this.value()) {
      if (entry === row) {
        return entry.relevancies[relevancy].checked;
      }
    }
    return false;
  }

  updateInputFields(row: RelevancyWeightsRow, relevancy: Relevancy) {
    const relevancies = this.getField(row).relevancies;

    this.updateChecked(relevancies, relevancy);
    this.updateWeight(relevancies);
  }

  private updateChecked(relevancies: FieldTree<Record<Relevancy, RelevancyType>, string, 'writable'>, relevancy: Relevancy) {
    relevancies[relevancy].checked().value.update((checked) => !checked);
  }

  private updateWeight(relevancies: FieldTree<Record<Relevancy, RelevancyType>, string, 'writable'>) {
    const fields = Object.values(Relevancy)
      .map((key) => relevancies[key]);

    const checkedCount = fields.filter((field) => field.checked()
      .value()).length;

    const autoWeights: Record<number, number> = { 1: 100,
      2: 50 };
    const autoWeight = autoWeights[checkedCount] ?? 0;

    for (const field of fields) {
      field.weight().value.set(field.checked()
        .value() ? autoWeight : 0);
    }
  }

  readonly rows: FieldTree<DegreeCalculationModel[]> = form(this.value as unknown as WritableSignal<DegreeCalculationModel[]>, (rows) => applyEach(rows, (row) => {
    disableField(row, {
      when: () => this.disabled()
    });

    Object.values(Relevancy)
      .forEach((relevancy) => {
        min(row.relevancies[relevancy].weight, 0);
        max(row.relevancies[relevancy].weight, 100);

        disableField(row.relevancies[relevancy].weight, {
          when: ({ valueOf }) => {
            return this.disabled() || !valueOf(row.relevancies[relevancy].checked);
          }
        });
      });
  }));

  getRelevancyField(rowId: RelevancyWeightsRow, column: Relevancy) {
    const rows = this.rows;
    for (const entry of rows) {
      if (entry()
        .value() === rowId) {
        return entry.relevancies[column].weight;
      }
    }
    throw new Error('Field does not exist');
  }

  getField(rowId: RelevancyWeightsRow): FieldTree<DegreeCalculationModel, number, 'writable'> {
    const rows = this.rows;
    for (const entry of rows) {
      if (entry()
        .value() === rowId) {
        return entry;
      }
    }
    throw new Error('Field does not exist');
  }

  private readonly invalidRows: Signal<Set<T>> = computed(() => {
    const errors = this.errors() as InvalidTotalError<T>[];
    return new Set(errors
      .map((error) => error?.row));
  });

  isRowInvalid(row: T): boolean {
    return this.invalidRows()
      .has(row);
  }
}
