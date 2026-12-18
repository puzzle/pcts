import { Page } from './page';
import formPage from './formPage';
import { tid } from '../support/helper/id-helper';

class ModalPage extends Page {
  modalTitle() {
    return cy.get(tid('modal-title'));
  }

  checkModalIsClosed() {
    cy.get('.mat-dialog-container')
      .should('not.exist');
  }

  selectAutoCompleteValue = (modelName: string, value: string) => {
    formPage.type(`${modelName}`, value.slice(0, 3));
    cy.get('mat-option')
      .contains(value)
      .click();
  };

  selectTextField = (textFieldName: string, value: string) => {
    formPage.type(`${textFieldName}`, value);
  };

  checkModalIconButtonVisible() {
    cy.get(tid('close-modal-icon-button'))
      .should('be.visible');
  }

  checkModalIconButtonFocused() {
    cy.get(tid('close-modal-icon-button'))
      .should('be.focused');
  }
}
export default new ModalPage();
