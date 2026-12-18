import './commands';

declare global {
  export namespace Cypress {
    interface Chainable {
      visitDefaultPage(): void;
      loginAsUser(user: any): Chainable;
      logout(): void;
    }
  }
}
