import { Page } from './page';
import { EmploymentState } from '../../src/app/shared/enum/employment-state.enum';
import { tid } from '../support/helper/id-helper';

class OverviewPage extends Page {
  visit() {
    cy.visit('/');
  }

  title() {
    return cy.get(tid('member-title'));
  }

  fillSearchInput(text: string) {
    cy
      .get(tid('search-input'))
      .clear()
      .type(text);
  }

  memberTable() {
    return cy.get(tid('member-table'));
  }

  memberRows() {
    return cy.get(tid('member-row'));
  }

  firstMemberRows() {
    return cy.get(tid('member-row'))
      .first();
  }

  noResultsRow() {
    return cy.get(tid('no-results-row'));
  }

  resetEmploymentStateFilter() {
    return cy.get(tid('all'));
  }

  filterByState(state: EmploymentState) {
    return cy.get(tid(state));
  }

  createMemberButton() {
    return cy.get(tid('add-member-button'));
  }

  getMemberByFullName(firstName: string, lastName: string) {
    return this.memberTable()
      .find(tid('member-row'))
      .contains(firstName + ' ' + lastName);
  }

  sortAttribute(sortAttribute: string) {
    return cy.get(tid(sortAttribute + '-sort'))
      .click();
  }
}

export default new OverviewPage();
