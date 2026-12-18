import { tid } from './helper/id-helper';

Cypress.Commands.add('loginAsUser', (user: any) => {
  cy.session(user.username, () => {
    loginWithCredentials(user.username, user.password);
  }, {
    validate() {
      cy.visit('/');
      cy.url()
        .should('not.include', Cypress.expose('LOGIN_URL'));
    }
  });
});

Cypress.Commands.add('logout', () => {
  cy.title()
    .should('equal', 'PCTS');
  cy.get(tid('user-options'))
    .as('userOptions');
  cy.get('@userOptions')
    .click();

  cy.get(tid('logout'))
    .as('logoutButton');
  cy.get('@logoutButton')
    .click();
});

function loginWithCredentials(username: string, password: string) {
  cy.visit('/');

  cy.origin(Cypress.expose('LOGIN_URL'), { args: { username,
    password } }, ({ username, password }) => {
    cy.get('input[name="username"]')
      .type(username);
    cy.get('input[name="password"]')
      .type(password);
    cy.get('button[type="submit"]')
      .click();
  });

  cy.url()
    .should('include', Cypress.config().baseUrl);
}
