import { errorColor, successColor } from '../support/helper/colors';
import { tid } from '../support/helper/id-helper';

class FormPage {
  visitAdd(modelPathName: string) {
    cy.visit(`/${modelPathName}/add`);
    cy.url()
      .should('include', `/${modelPathName}/add`);
    return this;
  }

  visitEdit(modelId: number | string, modelPathName: string) {
    cy.visit(`/${modelPathName}/${modelId}/edit`);
    cy.url()
      .should('include', `/${modelPathName}/${modelId}/edit`);
    return this;
  }

  get submitButton() {
    return cy.get(tid('submit-button'));
  }

  save() {
    this.submitButton.click();
    return this;
  }

  clearAndBlur(fieldName: string) {
    cy.get(tid(fieldName))
      .type('123')
      .clear()
      .blur();
  }

  typeAndBlur(fieldName: string, text: string) {
    cy.get(tid(fieldName))
      .should('be.visible')
      .focus();
    cy.get(tid(fieldName))
      .type(text);
    cy.get(tid(fieldName))
      .should('be.focused')
      .blur();
    return this;
  }

  type(fieldName: string, text: string) {
    cy.get(tid(fieldName))
      .type(text);
    return this;
  }

  shouldHaveTitle(expectedTitle: string, modelName: string) {
    cy.get(tid('title'))
      .should('include.text', modelName + ' ' + expectedTitle);
    return this;
  }

  submitButtonShouldBe(state: 'enabled' | 'disabled') {
    this.submitButton.should(`be.${state}`);
  }

  clickSubmitMenuItem(buttonType: string) {
    cy.get(tid('menu-button'))
      .click();
    cy.get(tid(`menu-item-${buttonType}`))
      .click();
  }

  shouldShowValidationError(message: string, fieldName: string) {
    cy.get(tid('validation-error'))
      .should('include.text', message);

    cy.get(tid('validation-error'))
      .parents('mat-form-field')
      .find('input')
      .invoke('attr', 'data-testid')
      .should('eq', fieldName);
    return this;
  }

  shouldHaveFieldValue(fieldName: string, value: string) {
    cy.get(tid(fieldName))
      .should('have.value', value);
  }

  shouldShowErrorToast(message: string) {
    cy.get(tid('toaster-message'))
      .should('include.text', message)
      .should('have.css', 'background-color')
      .and('eq', errorColor());
  }

  shouldShowSuccessToast(message: string) {
    cy.get(tid('toaster-message'))
      .should('include.text', message)
      .should('have.css', 'background-color')
      .and('eq', successColor());
  }

  removeRole(roleName: string) {
    cy.contains('mat-chip-row', roleName)
      .should('exist')
      .click()
      .type('{backspace}');
  }

  selectRole(roleName: string) {
    this.type('roles', roleName);
    cy.get('mat-option')
      .contains(roleName)
      .click();
  }

  hasRole(roleName: string): Cypress.Chainable<boolean> {
    return cy.get('mat-chip-grid')
      .then((grid) => grid
        .find('mat-chip-row')
        .toArray()
        .some((element) => element.textContent?.includes(roleName)));
  }
}

export default new FormPage();
