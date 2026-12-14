
type QueryFn = (subject?: unknown) => JQuery<HTMLElement>;

const invokeQuery = (name: string, ...args: unknown[]): QueryFn => (cy as unknown as { now: (cmd: string, ...a: unknown[]) => QueryFn }).now(name, ...args);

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

Cypress.Commands.addQuery('getByTestId', function(testId: string, text?: string) {
  const selector = `[data-testid="${testId}"]`;
  const getFn = invokeQuery('get', selector, { log: false });
  const containsFn = text ? invokeQuery('contains', text, { log: false }) : null;

  const log = Cypress.log({
    name: 'getByTestId',
    message: text ? `${testId}, "${text}"` : testId,
    consoleProps: () => ({ testId,
      text,
      selector })
  });

  return (subject: unknown) => {
    const elements = getFn(subject);

    if (!containsFn || !elements || elements.length === 0) {
      log?.set({ $el: elements });
      return elements;
    }

    const matched = containsFn(elements);
    log?.set({ $el: matched });
    return matched;
  };
});

Cypress.Commands.addQuery('findByTestId', function(testId: string, text?: string) {
  const selector = `[data-testid="${testId}"]`;
  const findFn = invokeQuery('find', selector, { log: false });
  const containsFn = text ? invokeQuery('contains', text, { log: false }) : null;

  const log = Cypress.log({
    name: 'findByTestId',
    message: text ? `${testId}, "${text}"` : testId,
    consoleProps: () => ({ testId,
      text,
      selector })
  });

  return (subject: JQuery<HTMLElement>) => {
    if (!subject || subject.length === 0) {
      return Cypress.$();
    }

    const elements = findFn(subject);

    if (!containsFn || !elements || elements.length === 0) {
      log?.set({ $el: elements });
      return elements;
    }

    const matched = containsFn(elements);
    log?.set({ $el: matched });
    return matched;
  };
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
