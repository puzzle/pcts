import { OrganisationUnitModel } from '../organisation-unit/organisation-unit.model';
import { EmploymentState } from '../../shared/enum/employment-state.enum';
import { RoleModel } from '../roles/role.model';

export interface MemberModel {
  id: number;
  firstName: string;
  lastName: string;
  birthDate: Date;
  abbreviation: string | null;
  employmentState: EmploymentState;
  organisationUnit: OrganisationUnitModel;
  dateOfHire: Date | null;
  roles: RoleModel[];
}
