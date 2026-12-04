import memberDetailPage from '../pages/memberDetailPage';
import * as users from '../fixtures/users.json';

describe('MemberOverviewComponent', () => {
  beforeEach(() => {
    // Equals to 'Lena Müller'
    cy.loginAsUser(users.gl);
    memberDetailPage.visit(1);
  });

  it('should display everything about the selected member', () => {
    memberDetailPage.memberName()
      .should('include.text', 'Lena Müller');

    memberDetailPage.memberDetailTitle()
      .should('include.text', 'Personalien');

    memberDetailPage.memberDetailData()
      .should('contain.text', 'Kürzel: LM')
      .should('contain.text', 'Geburtsdatum:10.08.1999')
      .should('contain.text', 'Anstellungsdatum: 15.07.2021')
      .should('contain.text', 'Anstellungsstatus:Member')
      .should('contain.text', 'Division: /zh');
  });

  it('should navigate to edit page', () => {
    memberDetailPage.editMemberButton()
      .click();

    cy.url()
      .should('include', '/member/1/edit');
  });

  it('should display alternative message when dateOfHire, abbreviation and division is not set', () => {
    // Equals to 'Sophie Keller'
    memberDetailPage.visit(3);
    memberDetailPage.memberName()
      .should('include.text', 'Sophie Keller');


    memberDetailPage.memberDetailData()
      .should('include.text', 'Anstellungsdatum: -')
      .should('include.text', 'Kürzel: -')
      .should('include.text', 'Division: -');
  });

  it('should display cv tab', () => {
    memberDetailPage.memberCvTab()
      .should('include.text', 'CV')
      .should('include.text', 'Ausbildung')
      .should('include.text', 'Berufs- und Lebenserfahrung')
      .should('include.text', 'Zertifikate')
      .should('include.text', 'Führungserfahrung');
  });

  it('should display right role tabs', () => {
    memberDetailPage.memberCvTab()
      .should('include.text', 'CV')
      .should('include.text', 'Administrator')
      .should('include.text', 'Intern');
  });

  it('should display role and there points', () => {
    memberDetailPage.assertRoleWithPoints('Administrator', '7.50');
    memberDetailPage.assertRoleWithPoints('Intern', '4.55');
  });

  it('should navigate on copy to another role click', () => {
    cy.intercept('GET', 'http://localhost:4200/api/v1/calculations/15/copy?roleId=1')
      .as('copyRequest');

    memberDetailPage.switchTab('Intern');
    cy.getByTestId('three-dot-menu')
      .first()
      .click();
    cy.getByTestId('role-menu-trigger')
      .click();
    cy.getByTestId('role-button')
      .contains('Administrator')
      .click();

    cy.wait('@copyRequest')
      .then((interception) => {
        expect(interception.response?.statusCode).to.eq(200);

        const body = interception.response?.body;
        expect(body.id).to.eq(null)
        expect(body.state).to.eq('DRAFT');
        expect(body.publicationDate).to.eq(null);
        expect(body.publicizedBy).to.eq(null);
        expect(body.points).to.eq(0);

        expect(body.member).to.include({
          id: 1,
          abbreviation: 'LM'
        });
        expect(body.role).to.include({
          id: 1,
          name: 'Administrator'
        });

        expect(body.certificateCalculations).to.have.length(1);
        expect(body.certificateCalculations[0].id).to.be.null;
        expect(body.certificateCalculations[0].certificate.id).to.eq(1);
        expect(body.leadershipExperienceCalculations).to.be.empty;
        expect(body.degreeCalculations).not.to.be.empty;
        expect(body.experienceCalculations).not.to.be.empty;
      });
    cy.url()
      .should('include', '/calculation/new/');
    cy.url()
      .should('include', '?copyFrom=');
  });
});
