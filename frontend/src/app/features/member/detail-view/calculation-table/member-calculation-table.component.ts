import { Component, computed, inject, input } from '@angular/core';
import { GenericTableComponent } from '../../../../shared/generic-table/generic-table.component';
import { MemberService } from '../../member.service';
import { CrudButtonComponent } from '../../../../shared/button/crud-button/crud-button.component';
import { ScopedTranslationPipe } from '../../../../shared/pipes/scoped-translation-pipe';
import { rxResource } from '@angular/core/rxjs-interop';
import { getCalculationTable } from '../cv/member-detail-cv-table-definition';
import { Router } from '@angular/router';
import { MatIconButton } from '@angular/material/button';
import { CalculationModel } from '../../../calculations/calculationDto';
import { CalculationFormComponent } from '../../../calculations/calculation-form/calculation-form.component';
import { AuthService } from '../../../../core/auth/auth.service';
import { HintBoxComponent } from '../../../../shared/hint-box/hint-box.component';
import { DatePipe } from '@angular/common';
import { ColumnTemplateDirective } from '../../../../shared/generic-table/column-template/column-template.directive';
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { MatIcon } from '@angular/material/icon';
import { RoleModel } from '../../../roles/role.model';

@Component({
  selector: 'app-member-calculation-table',
  imports: [
    GenericTableComponent,
    CrudButtonComponent,
    ScopedTranslationPipe,
    ColumnTemplateDirective,
    MatIconButton,
    MatMenuTrigger,
    MatIcon,
    MatMenu,
    MatMenuItem,
    CalculationFormComponent,
    HintBoxComponent,
    DatePipe
  ],
  templateUrl: './member-calculation-table.component.html'
})
export class MemberCalculationTableComponent {
  private readonly memberService = inject(MemberService);

  private readonly router = inject(Router);

  protected readonly authService = inject(AuthService);

  memberId = input.required<number>();

  roleId = input<number>();

  roles = input<RoleModel[]>([]);

  calculationsResource = rxResource({
    params: () => ({ memberId: this.memberId(),
      roleId: this.roleId() }),

    stream: ({ params }) => this.memberService.getCalculationsByMemberIdAndOptionalRoleId(params.memberId, params.roleId),

    defaultValue: []
  });

  calculationTable = computed(() => {
    const table = getCalculationTable();
    table.data = this.calculationsResource.value();
    return table;
  });

  openCalculation(model: CalculationModel) {
    this.router.navigate([
      '/member',
      this.memberId(),
      'calculation',
      model.id
    ]);
  }


  createCalculation = () => {
    this.router.navigate([
      '/member',
      this.memberId(),
      'calculation',
      'new',
      this.roleId()
    ]);
  };

  copyCalculation(calculationId: number, roleId: number) {
    this.router.navigate([
      '/member',
      this.memberId(),
      'calculation',
      'new',
      roleId
    ], { queryParams: { copyFrom: calculationId } });
  }
}
