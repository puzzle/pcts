import { Page } from './page';
import { tid } from '../support/helper/id-helper';

class CalculationDetailViewPage extends Page {
  pointsValue() {
    return cy.get('.points');
  }

  statusDropdown() {
    return cy.get('#status');
  }

  experienceTable() {
    return cy.get(tid('experience-table'));
  }

  degreeTable() {
    return cy.get(tid('degree-table'));
  }

  certificateTable() {
    return cy.get(tid('certificate-table'));
  }

  leadershipExperienceTable() {
    return cy.get(tid('leadership-experience-table'));
  }

  saveButton() {
    return cy.get(tid('calculation-save-button'));
  }

  cancelButton() {
    return cy.get(tid('calculation-cancel-button'));
  }

  setStatus(status: 'Entwurf' | 'Aktiv' | 'Archiviert') {
    this.statusDropdown()
      .click();

    cy.get('mat-option')
      .contains(status)
      .click();
  }

  statusDropdownShouldBeDisabled() {
    this.statusDropdown()
      .should('have.class', 'mat-mdc-select-disabled');
  }

  statusDropdownShouldBeEnabled() {
    this.statusDropdown()
      .should('not.have.class', 'mat-mdc-select-disabled');
  }

  deleteButton() {
    return cy.get(tid('delete-calculation-button'));
  }
}

export default new CalculationDetailViewPage();
