import { tid } from './helper/id-helper';

type QueryFn = (subject?: unknown) => JQuery<HTMLElement>;

interface CypressWithNow {
  now: (commandName: string, ...args: unknown[]) => QueryFn;
}

/**
 * `cy.now` is Cypress's internal API for calling cypress built-in queries synchronously.
 * Regular `cy.*` commands cannot be used inside `addQuery` because they are asynchronous.
 */
function invokeQuery(name: string, ...args: unknown[]): QueryFn {
  return (cy as CypressWithNow).now(name, ...args);
}

function createTestIdQuery(baseQuery: 'get' | 'find') {
  return function(testId: string, text?: string) {
    const selector = `[data-testid="${testId}"]`;
    const findElements = invokeQuery(baseQuery, selector);
    const filterByText = text ? invokeQuery('contains', text) : null;

    return (subject?: JQuery<HTMLElement>) => {
      if (baseQuery === 'find' && !subject?.length) {
        return Cypress.$();
      }

      const elements = findElements(subject);

      return filterByText && elements?.length
        ? filterByText(elements)
        : elements;
    };
  };
}

Cypress.Commands.addQuery('getByTestId', createTestIdQuery('get'));
Cypress.Commands.addQuery('findByTestId', createTestIdQuery('find'));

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
