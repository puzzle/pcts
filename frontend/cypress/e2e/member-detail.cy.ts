import memberDetailPage from '../pages/memberDetailPage';
import * as users from '../fixtures/users.json';
import { TableHelper } from '../support/helper/table-helper';
import { Relevancy } from '../../src/app/features/calculations/relevancy.enum';
import calculationDetailViewPage from '../pages/calculationDetailViewPage';
import formPage from '../pages/formPage';
import { memberCalculationTableData1 } from '../support/helper/table-data';
import { tid } from '../support/helper/id-helper';

const updateMemberRoles = (memberId: number, action: () => void) => {
  cy.intercept('PUT', `**/api/v1/members/${memberId}`)
    .as('updateMember');

  memberDetailPage.editMemberButton()
    .click();
  cy.get(tid('firstName'))
    .should('not.have.value', '');

  action();
  formPage.save();

  cy.wait('@updateMember')
    .its('response.statusCode')
    .should('eq', 200);
  cy.url()
    .should('match', new RegExp(`/member/${memberId}$`));
};

describe('MemberDetailView', () => {
  beforeEach(() => {
    cy.loginAsUser(users.gl);
  });

  it('should display everything about the selected member', () => {
    memberDetailPage.visit(1);
    memberDetailPage.memberName()
      .should('include.text', 'Lena Müller');

    memberDetailPage.memberDetailTitle()
      .should('include.text', 'Personalien');

    memberDetailPage.memberDetailData()
      .should('contain.text', 'Kürzel: LM')
      .should('contain.text', 'Geburtsdatum:10.08.1999')
      .should('contain.text', 'Anstellungsdatum: 15.07.2021')
      .should('contain.text', 'Anstellungsstatus:Member')
      .should('contain.text', 'Division: /zh');
  });

  it('should navigate to edit page', () => {
    memberDetailPage.visit(1);
    memberDetailPage.editMemberButton()
      .click();

    cy.url()
      .should('include', '/member/1/edit');
  });

  it('should display alternative message when dateOfHire, abbreviation and division is not set', () => {
    // Equals to 'Sophie Keller'
    memberDetailPage.visit(3);
    memberDetailPage.memberName()
      .should('include.text', 'Sophie Keller');


    memberDetailPage.memberDetailData()
      .should('include.text', 'Anstellungsdatum: -')
      .should('include.text', 'Kürzel: -')
      .should('include.text', 'Division: -');
  });

  it('should display cv tab', () => {
    memberDetailPage.visit(1);
    memberDetailPage.memberCvTab()
      .should('include.text', 'CV')
      .should('include.text', 'Ausbildung')
      .should('include.text', 'Berufs- und Lebenserfahrung')
      .should('include.text', 'Zertifikate')
      .should('include.text', 'Führungserfahrung');
  });

  it('should display right role tabs', () => {
    memberDetailPage.visit(1);
    memberDetailPage.memberCvTab()
      .should('include.text', 'CV')
      .should('include.text', 'Administrator')
      .should('include.text', 'Intern');
  });

  it('should display role', () => {
    memberDetailPage.visit(1);
    memberDetailPage.assertRole('Administrator');
    memberDetailPage.assertRole('Intern');
  });

  it('should navigate on copy to another role click', () => {
    memberDetailPage.visit(1);
    const experienceTableHelper = TableHelper.withTableTestId('experience-table');
    const degreeTableHelper = TableHelper.withTableTestId('degree-table');
    cy.intercept('GET', 'http://localhost:4200/api/v1/calculations/15/copy?roleId=1')
      .as('copyRequest');

    memberDetailPage.switchTab('Intern');
    cy.get(tid('three-dot-menu'))
      .first()
      .click();
    cy.get(tid('role-menu-trigger'))
      .click();
    cy.get(tid('role-button'))
      .contains('Administrator')
      .click();

    cy.wait('@copyRequest')
      .then((interception) => {
        expect(interception.response?.statusCode).to.eq(200);
        expect(interception.response?.body.id).to.eq(null);
        expect(interception.response?.body.state).to.eq('DRAFT');
        expect(interception.response?.body.publicationDate).to.eq(null);
        expect(interception.response?.body.publicizedBy).to.eq(null);
        expect(interception.response?.body.points).to.eq(0);
        expect(interception.response?.body.member).to.contain({
          id: 1,
          abbreviation: 'LM'
        });
        expect(interception.response?.body.role).to.contain({
          id: 1,
          name: 'Administrator',
          isManagement: true
        });
        expect(interception.response?.body.certificateCalculations).to.have.length(1);
        expect(interception.response?.body.certificateCalculations[0].id).to.eq(null);
        expect(interception.response?.body.certificateCalculations[0].certificate.id).to.eq(1);
        expect(interception.response?.body.leadershipExperienceCalculations).not.to.have.length(0);
        expect(interception.response?.body.degreeCalculations).not.to.have.length(0);

        expect(interception.response?.body.experienceCalculations).not.to.have.length(0);
        expect(interception.response?.body.experienceCalculations).to.have.length.greaterThan(2);
      });
    cy.url()
      .should('include', '/calculation/new/');
    cy.url()
      .should('include', '?copyFrom=');

    experienceTableHelper.tableRows()
      .each(($row, index) => {
        experienceTableHelper.selectRowRelevancy($row, Relevancy.STRONGLY);

        experienceTableHelper.tableRows()
          .eq(index)
          .contains('mat-icon', 'warning')
          .should('not.exist');
      });

    degreeTableHelper.tableRows()
      .each(($row) => {
        degreeTableHelper.expandRow($row);

        degreeTableHelper.setRowCheckboxRelevancy($row, Relevancy.NORMAL);
        degreeTableHelper.setRowPercentage($row, Relevancy.NORMAL, 100);

        degreeTableHelper.expectNoWarning($row);
      });

    cy.intercept('POST', '**/api/v1/calculations')
      .as('createCalculation');

    calculationDetailViewPage.saveButton()
      .click();

    cy.wait('@createCalculation')
      .then((interception) => {
        expect(interception.response?.statusCode).to.eq(201);
      });

    formPage.shouldShowSuccessToast('PCTS-Berechnung wurde erfolgreich erstellt.');
  });

  describe('Role Management', () => {
    beforeEach(() => {
      memberDetailPage.visit(1);
    });

    afterEach(() => {
      memberDetailPage.visit(1);
      updateMemberRoles(1, () => {
        formPage.hasRole('Developer')
          .then((exists) => {
            if (exists) {
              formPage.removeRole('Developer');
            }
          });
        formPage.hasRole('Intern')
          .then((exists) => {
            if (!exists) {
              formPage.selectRole('Intern');
            }
          });
      });
    });

    it('should display role tab when adding a new role in member form', () => {
      updateMemberRoles(1, () => formPage.selectRole('Developer'));

      memberDetailPage.memberCvTab()
        .should('include.text', 'Developer');
    });

    it('should hide role tabs when removing roles in member form', () => {
      updateMemberRoles(1, () => formPage.removeRole('Intern'));

      memberDetailPage.memberCvTab()
        .should('not.include.text', 'Intern');
    });

    it('should restore active calculation of role after temporarily removing the role', () => {
      updateMemberRoles(1, () => formPage.removeRole('Intern'));
      updateMemberRoles(1, () => formPage.selectRole('Intern'));

      memberDetailPage.switchTab('Intern');

      const calculationTableHelper = TableHelper.withTableTestId('member-calculation-table');

      calculationTableHelper.expectLengthOfTable(1);
      calculationTableHelper.expectTableContains(memberCalculationTableData1);
    });
  });
});
