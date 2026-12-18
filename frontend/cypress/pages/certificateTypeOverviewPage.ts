import { Page } from './page';
import { tid } from '../support/helper/id-helper';

class CertificateTypeOverviewPage extends Page {
  visit() {
    cy.visit('/certificate');
  }

  visitViaButton() {
    cy.get(tid('certificate-overview'))
      .click();
    return this;
  }

  table() {
    return cy.get(tid('generic-table'));
  }

  certificateRows() {
    return cy.get(tid('expand-row'));
  }

  firstCertificateRow() {
    return this.certificateRows()
      .first();
  }

  certificateDetailView() {
    return cy.get('.detail-content')
      .first();
  }

  tableRows() {
    return cy.get(tid('generic-table-row'));
  }

  tagFilter() {
    cy.get(tid('tag-field'))
      .click();
  }

  selectOptionFromTagFilter(value: string) {
    cy.get('mat-option')
      .contains(value)
      .click();
  }

  checkIfOptionFromTagFilterIsSelected(value: string) {
    cy.contains('mat-option', value)
      .find('mat-pseudo-checkbox')
      .should('have.class', 'mat-pseudo-checkbox-checked');
  }

  checkIfOptionFromTagFilterIsNotSelected(value: string) {
    cy.contains('mat-option', value)
      .should('be.visible')
      .find('mat-pseudo-checkbox')
      .should('not.have.class', 'mat-pseudo-checkbox-checked');
  }
}
export default new CertificateTypeOverviewPage();


