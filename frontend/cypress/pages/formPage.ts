import { errorColor, successColor } from '../support/helper/colors';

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
    return cy.getByTestId('submit-button');
  }

  save() {
    this.submitButton.click();
    return this;
  }

  clearAndBlur(fieldName: string) {
    cy.getByTestId(fieldName)
      .type('123')
      .clear()
      .blur();
  }

  typeAndBlur(fieldName: string, text: string) {
    cy.get(`[data-testid="${fieldName}"]`)
      .should('be.visible')
      .focus();
    cy.getByTestId(fieldName)
      .type(text);
    cy.getByTestId(fieldName)
      .should('be.focused')
      .blur();
    return this;
  }

  type(fieldName: string, text: string) {
    cy.getByTestId(fieldName)
      .type(text);
    return this;
  }

  shouldHaveTitle(expectedTitle: string, modelName: string) {
    cy.getByTestId('title')
      .should('include.text', modelName + ' ' + expectedTitle);
    return this;
  }

  submitButtonShouldBe(state: 'enabled' | 'disabled') {
    this.submitButton.should(`be.${state}`);
  }

  clickSubmitMenuItem(buttonType: string) {
    cy.getByTestId('menu-button')
      .click();
    cy.getByTestId(`menu-item-${buttonType}`)
      .click();
  }

  shouldShowValidationError(message: string, fieldName: string) {
    cy.getByTestId('validation-error')
      .should('include.text', message);

    cy.getByTestId('validation-error')
      .parents('mat-form-field')
      .find('input')
      .invoke('attr', 'data-testid')
      .should('eq', fieldName);
    return this;
  }


  shouldHaveFieldValue(fieldName: string, value: string) {
    cy.getByTestId(fieldName)
      .should('have.value', value);
  }

  shouldShowErrorToast(message: string) {
    cy.getByTestId('toaster-message')
      .should('include.text', message)
      .should('have.css', 'background-color')
      .and('eq', errorColor());
  }

  shouldShowSuccessToast(message: string) {
    cy.getByTestId('toaster-message')
      .should('include.text', message)
      .should('have.css', 'background-color')
      .and('eq', successColor());
  }

  removeRole(roleName: string) {
    cy.contains('mat-chip-row', roleName)
      .click()
      .type('{backspace}');
  }

  selectRole(roleName: string) {
    this.type('roles', roleName);
    cy.get('mat-option')
      .contains(roleName)
      .click();
  }
}

export default new FormPage();
