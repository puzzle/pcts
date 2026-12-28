import { Component, computed, effect, inject, input, viewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { ScopedTranslationPipe } from '../../../shared/pipes/scoped-translation-pipe';
import { CrudButtonComponent } from '../../../shared/button/crud-button/crud-button.component';
import { GenericCvContentComponent } from './generic-cv-content/generic-cv-content.component';
import { MatTab, MatTabGroup } from '@angular/material/tabs';
import { DegreeOverviewModel } from './cv/degree-overview.model';
import { CertificateOverviewModel } from './cv/certificate-overview.model';
import { LeadershipExperienceOverviewModel } from './cv/leadership-experience-overview.model';
import { ExperienceService } from '../../experiences/experience.service';
import { ExperienceModel } from '../../experiences/experience.model';
import { ExperienceModalComponent } from '../../experiences/experience-modal/experience-modal.component';
import { TranslationScopeDirective } from '../../../shared/translation-scope/translation-scope.directive';
import { CertificateService } from '../../certificates/certificate.service';
import { CertificateModel } from '../../certificates/certificate.model';
import { CertificateModalComponent } from '../../certificates/certificate-modal/certificate-modal.component';
import { PctsModalService } from '../../../shared/modal/pcts-modal.service';
import { MemberCalculationTableComponent } from './calculation-table/member-calculation-table.component';
import { LeadershipExperienceModel } from '../../leadership-experiences/leadership-experience.model';
import {
  LeadershipExperienceModalComponent
} from '../../leadership-experiences/leadership-experience-modal/leadership-experience-modal.component';
import { LeadershipExperienceService } from '../../leadership-experiences/leadership-experience.service';
import { ShowIfAdminDirective } from '../../../core/auth/directive/show-if-admin.directive';
import { DegreeModel } from '../../degrees/degree.model';
import { DegreeModalComponent } from '../../degrees/degree-modal/degree-modal.component';
import { DegreeService } from '../../degrees/degree.service';
import {
  getCertificateTable,
  getDegreeTable,
  getExperienceTable,
  getLeadershipExperienceTable
} from './cv/member-detail-cv-table-definition';
import { MemberService } from '../member.service';
import { rxResource } from '@angular/core/rxjs-interop';
import { ExperienceOverviewModel } from './cv/experience-overview.model';
import { RolePointsModel } from './RolePointsModel';
import { ScopedTranslationService } from '../../../shared/i18n-prefix.provider';

@Component({
  selector: 'app-member-detail-view',
  standalone: true,
  imports: [
    CommonModule,
    ScopedTranslationPipe,
    CrudButtonComponent,
    GenericCvContentComponent,
    MatTabGroup,
    MatTab,
    TranslationScopeDirective,
    MemberCalculationTableComponent,
    ShowIfAdminDirective
  ],
  templateUrl: './member-detail-view.component.html',
  styleUrls: ['./member-detail-view.component.scss']
})
export class MemberDetailViewComponent {
  private readonly modalService = inject(PctsModalService);

  private readonly memberService = inject(MemberService);

  private readonly router = inject(Router);

  private readonly route = inject(ActivatedRoute);

  private readonly certificateService = inject(CertificateService);

  private readonly degreeService = inject(DegreeService);

  private readonly experienceService = inject(ExperienceService);

  private readonly leadershipExperienceService = inject(LeadershipExperienceService);

  private readonly scopedTranslation = inject(ScopedTranslationService);

  tabIndex = input.required<number>();

  memberId = input.required<number>();

  tabGroup = viewChild(MatTabGroup);

  readonly memberOverviewResource = rxResource({
    params: () => this.memberId(),
    stream: ({ params: id }) => this.memberService.getMemberOverviewByMemberId(id)
  });

  readonly memberResource = rxResource({
    params: () => this.memberId(),
    stream: ({ params: id }) => this.memberService.getMemberById(id)
  });

  readonly rolePointsResource = rxResource({
    params: () => this.memberId(),
    stream: ({ params: id }) => this.memberService.getPointsForActiveCalculationsForRoleByMemberId(id),
    defaultValue: []
  });

  roles = computed(() => this.rolePointsResource.value()
    .map((rolePoint: RolePointsModel) => {
      return rolePoint.role;
    }));

  degreeData = computed(() => this.memberOverviewResource.value()?.cv.degrees ?? []);

  experienceData = computed(() => this.memberOverviewResource.value()?.cv.experiences ?? []);

  certificateData = computed(() => this.memberOverviewResource.value()?.cv.certificates ?? []);

  leadershipExperienceData = computed(() => this.memberOverviewResource.value()?.cv.leadershipExperiences ?? []);

  readonly experienceTable = getExperienceTable(this.scopedTranslation.instant('TODAY'));

  readonly certificateTable = getCertificateTable();

  readonly degreeTable = getDegreeTable(this.scopedTranslation.instant('TODAY'));

  readonly leadershipExperienceTable = getLeadershipExperienceTable();

  constructor() {
    effect(() => {
      const tabGroup = this.tabGroup();
      const rolePoints = this.rolePointsResource.value();
      if (tabGroup && rolePoints.length > 0) {
        tabGroup.selectedIndex = this.tabIndex();
      }
    });
  }

  addDegreeDialog = this.modalService
    .dialogOpener<DegreeModel>()
    .withComponent(DegreeModalComponent)
    .withOnSubmitMethod((model: DegreeModel) => {
      const currentMember = this.memberResource.value();

      if (currentMember) {
        model.member = currentMember;
      }

      return this.degreeService.addDegree(model);
    })
    .withOnSuccessMethod(() => this.memberOverviewResource.reload())
    .withSubmitOptionsForAdd()
    .withI18nPrefix('DEGREE.FORM.ADD')
    .build();

  addCertificateDialog = this.modalService
    .dialogOpener<CertificateModel>()
    .withComponent(CertificateModalComponent)
    .withOnSubmitMethod((model: CertificateModel) => {
      const currentMember = this.memberResource.value();

      if (currentMember) {
        model.member = currentMember;
      }

      return this.certificateService.addCertificate(model);
    })
    .withOnSuccessMethod(() => this.memberOverviewResource.reload())
    .withSubmitOptionsForAdd()
    .withI18nPrefix('CERTIFICATE.FORM.ADD')
    .build();

  addLeadershipExperienceDialog = this.modalService
    .dialogOpener<LeadershipExperienceModel>()
    .withComponent(LeadershipExperienceModalComponent)
    .withOnSubmitMethod((model: LeadershipExperienceModel) => {
      const currentMember = this.memberResource.value();

      if (currentMember) {
        model.member = currentMember;
      }

      return this.leadershipExperienceService.addLeadershipExperience(model);
    })
    .withOnSuccessMethod(() => this.memberOverviewResource.reload())
    .withSubmitOptionsForAdd()
    .withI18nPrefix('LEADERSHIP_EXPERIENCE.FORM.ADD')
    .build();

  addExperienceDialog = this.modalService
    .dialogOpener<ExperienceModel>()
    .withComponent(ExperienceModalComponent)
    .withOnSubmitMethod((model: ExperienceModel) => {
      const currentMember = this.memberResource.value();

      if (currentMember) {
        model.member = currentMember;
      }

      return this.experienceService.addExperience(model);
    })
    .withOnSuccessMethod(() => this.memberOverviewResource.reload())
    .withSubmitOptionsForAdd()
    .withI18nPrefix('EXPERIENCE.FORM.ADD')
    .build();

  private readonly openEditDegreeDialog = this.modalService
    .dialogOpener<DegreeModel>()
    .withComponent(DegreeModalComponent)
    .withOnSubmitMethod((model: DegreeModel) => this.degreeService.updateDegree(model.id, model))
    .withOnSuccessMethod(() => this.memberOverviewResource.reload())
    .withSubmitOptionsForEdit()
    .withI18nPrefix('DEGREE.FORM.EDIT')
    .withOnDeleteMethod((id: number) => this.degreeService.deleteDegree(id))
    .build();

  editDegreeDialog(row: DegreeOverviewModel) {
    this.degreeService.getDegreeById(row.id)
      .subscribe((degree: DegreeModel) => {
        this.openEditDegreeDialog(degree);
      });
  }

  private readonly openEditCertificateDialog = this.modalService
    .dialogOpener<CertificateModel>()
    .withComponent(CertificateModalComponent)
    .withOnSubmitMethod((model: CertificateModel) => this.certificateService.updateCertificate(model.id, model))
    .withOnSuccessMethod(() => this.memberOverviewResource.reload())
    .withSubmitOptionsForEdit()
    .withI18nPrefix('CERTIFICATE.FORM.EDIT')
    .withOnDeleteMethod((id: number) => this.certificateService.deleteCertificate(id))
    .build();

  editCertificateDialog(row: CertificateOverviewModel) {
    this.certificateService.getCertificateById(row.id)
      .subscribe((certificate: CertificateModel) => {
        this.openEditCertificateDialog(certificate);
      });
  }

  private readonly openEditLeadershipExperienceDialog = this.modalService
    .dialogOpener<LeadershipExperienceModel>()
    .withComponent(LeadershipExperienceModalComponent)
    .withOnSubmitMethod((model: LeadershipExperienceModel) => this.leadershipExperienceService.updateLeadershipExperience(model.id, model))
    .withOnSuccessMethod(() => this.memberOverviewResource.reload())
    .withSubmitOptionsForEdit()
    .withI18nPrefix('LEADERSHIP_EXPERIENCE.FORM.EDIT')
    .withOnDeleteMethod((id: number) => this.leadershipExperienceService.deleteLeadershipExperience(id))
    .build();

  editLeadershipExperienceDialog(row: LeadershipExperienceOverviewModel) {
    this.leadershipExperienceService.getLeadershipExperienceById(row.id)
      .subscribe((leadershipExperience: LeadershipExperienceModel) => {
        this.openEditLeadershipExperienceDialog(leadershipExperience);
      });
  }

  private readonly openEditExperienceDialog = this.modalService
    .dialogOpener<ExperienceModel>()
    .withComponent(ExperienceModalComponent)
    .withOnSubmitMethod((model: ExperienceModel) => this.experienceService.updateExperience(model.id, model))
    .withOnSuccessMethod(() => this.memberOverviewResource.reload())
    .withSubmitOptionsForEdit()
    .withI18nPrefix('EXPERIENCE.FORM.EDIT')
    .withOnDeleteMethod((id: number) => this.experienceService.deleteExperience(id))
    .build();

  editExperienceDialog(row: ExperienceOverviewModel) {
    this.experienceService.getExperienceById(row.id)
      .subscribe((experience: ExperienceModel) => {
        this.openEditExperienceDialog(experience);
      });
  }

  onTabIndexChange(index: number) {
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { tabIndex: index },
      queryParamsHandling: 'merge',
      replaceUrl: true
    });
  }
}
