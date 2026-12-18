import { Page } from './page';
import { tid } from '../support/helper/id-helper';

class MemberDetailPage extends Page {
  visit(id: number) {
    cy.visit(`/member/${id}`);
    return this;
  }

  switchTab(tabLabel: string) {
    cy.get(tid('cv-tab'))
      .find('.mdc-tab')
      .contains(tabLabel)
      .click();

    return this;
  }

  openModalButton(mode: string, modelName: string) {
    return cy.get(tid(`${mode}-${modelName}-button`));
  }

  editMemberButton() {
    return cy.get(tid('edit-member-button'));
  }

  memberDetailData() {
    return cy.get(tid('member-detail-data'));
  }

  memberName() {
    return cy.get(tid('member-name'));
  }

  memberDetailTitle() {
    return cy.get(tid('member-detail-title'));
  }

  memberCvTab() {
    return cy.get(tid('cv-tab'));
  }

  rolePointBox(roleName: string) {
    return cy.get(tid(`role-points-${roleName}`));
  }

  assertRoleWithPoints(role: string, points: string) {
    this.rolePointBox(role)
      .should('include.text', role)
      .and('include.text', points);
  }

  addCalculation() {
    return cy.get(tid('add-calculation-button'));
  }
}

export default new MemberDetailPage();
