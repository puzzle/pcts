type QueryFn = (subject?: unknown) => JQuery<HTMLElement>;

interface CypressWithNow {
  now: (commandName: string, ...args: unknown[]) => QueryFn;
}

/**
 * Delegates to Cypress's built-in queries (`get`, `find`, `contains`) via the
 * internal `cy.now` API so `cy.within()`, Shadow DOM, and exact `.contains()`
 * semantics are preserved across retries.
 */
function invokeQuery(name: string, ...args: unknown[]): QueryFn {
  return (cy as unknown as CypressWithNow).now(name, ...args);
}

function createTestIdQuery(commandName: 'getByTestId' | 'findByTestId',
  baseQuery: 'get' | 'find') {
  return function(testId: string, text?: string) {
    const selector = `[data-testid="${testId}"]`;
    const findElements = invokeQuery(baseQuery, selector, { log: false });
    const filterByText = text ? invokeQuery('contains', text, { log: false }) : null;

    const log = Cypress.log({
      name: commandName,
      message: text ? `${testId}, "${text}"` : testId,
      consoleProps: () => ({ testId,
        text,
        selector })
    });

    return (subject?: JQuery<HTMLElement>) => {
      if (baseQuery === 'find' && !subject?.length) {
        return Cypress.$();
      }

      const elements = findElements(subject);

      // Skip `contains` while nothing matched yet so it does not search globally
      const result = filterByText && elements?.length
        ? filterByText(elements)
        : elements;

      log?.set({ $el: result });
      return result;
    };
  };
}

Cypress.Commands.addQuery('getByTestId', createTestIdQuery('getByTestId', 'get'));
Cypress.Commands.addQuery('findByTestId', createTestIdQuery('findByTestId', 'find'));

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
  cy.getByTestId('user-options')
    .as('userOptions');
  cy.get('@userOptions')
    .click();

  cy.getByTestId('logout')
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
