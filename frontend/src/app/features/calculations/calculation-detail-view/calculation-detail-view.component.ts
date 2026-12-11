import { Component, inject, input } from '@angular/core';
import { Router } from '@angular/router';
import { DatePipe } from '@angular/common';
import { MatButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { ScopedTranslationPipe } from '../../../shared/pipes/scoped-translation-pipe';

import { CalculationService } from '../calculation.service';
import { CalculationModel } from '../calculationDto';
import { CalculationFormComponent } from '../calculation-form/calculation-form.component';
import { SubmitButtonComponent } from '../../../shared/submit-button/submit-button.component';
import { CalculationState } from '../calculation-state.enum';
import { CancelButtonComponent } from '../../../shared/cancel-button/cancel-button.component';
import { FieldTree, submit } from '@angular/forms/signals';
import { CrudButtonComponent } from '../../../shared/crud-button/crud-button.component';
import { DeleteButtonComponent } from '../../../shared/delete-button.component/delete-button.component';
import { InfoIconComponent } from '../../../shared/icon-tooltip/info-icon/info-icon.component';

@Component({
  selector: 'app-calculation-detail-view',
  standalone: true,
  imports: [
    CalculationFormComponent,
    MatButton,
    MatIcon,
    ScopedTranslationPipe,
    DatePipe,
    SubmitButtonComponent,
    CancelButtonComponent,
    CrudButtonComponent,
    DeleteButtonComponent,
    InfoIconComponent
  ],
  templateUrl: './calculation-detail-view.component.html',
  styleUrl: 'calculation-detail-view.component.scss'
})
export class CalculationDetailViewComponent {
  private readonly calculationService = inject(CalculationService);

  private readonly router = inject(Router);

  calculation = input.required<CalculationModel>();

  isCreate = input.required<boolean>();

  routeToCV() {
    this.router.navigate(['member',
      this.calculation().member.id]);
  }

  async save(calculationForm: FieldTree<CalculationModel>) {
    await submit(calculationForm, {
      ignoreValidators: 'none',
      action: (form) => new Promise((resolve) => {
        const method = this.isCreate() ? this.calculationService.addCalculation(form()
          .value()) : this.calculationService.updateCalculation(this.calculation().id, form()
          .value());
        method.subscribe({
          next: () => this.routeToCV(),
          error: () => resolve(undefined)
        });
      })
    });
  }

  deleteCalculation(): void {
    this.calculationService.deleteCalculation(this.calculation().id)
      .subscribe(() => {
        this.routeToCV();
      });
  }

  isState(state: CalculationState): boolean {
    return this.calculation().state === state;
  }

  protected readonly CalculationState = CalculationState;
}
