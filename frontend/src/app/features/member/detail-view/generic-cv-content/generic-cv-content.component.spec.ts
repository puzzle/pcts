import { ComponentFixture, TestBed } from '@angular/core/testing';
import { GenericCvContentComponent } from './generic-cv-content.component';
import { degreeOverviewList } from '../../../../shared/test/test-data';
import { provideRouter } from '@angular/router';
import { TableConfig } from '../../../../shared/generic-table/table-config';
import { AuthService } from '../../../../core/auth/auth.service';

describe('GenericCvContentComponent', () => {
  let component: GenericCvContentComponent<any>;
  let fixture: ComponentFixture<GenericCvContentComponent<any>>;
  let authServiceMock: jest.Mocked<AuthService>;
  let mockConfig: TableConfig<any>;

  beforeEach(async() => {
    authServiceMock = {
      isAdmin: jest.fn()
    } as unknown as jest.Mocked<AuthService>;

    mockConfig = new TableConfig<any>([]);

    await TestBed.configureTestingModule({
      imports: [GenericCvContentComponent],
      providers: [provideRouter([]),
        {
          provide: AuthService,
          useValue: authServiceMock
        }]
    })
      .compileComponents();

    fixture = TestBed.createComponent(GenericCvContentComponent);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    fixture.componentRef.setInput('config', mockConfig);
    fixture.componentRef.setInput('data', []);
    fixture.detectChanges();
    expect(component)
      .toBeTruthy();
  });

  it('should expose input config and data reactively', () => {
    fixture.componentRef.setInput('config', mockConfig);
    fixture.componentRef.setInput('data', degreeOverviewList);

    fixture.detectChanges();

    expect(component.config())
      .toBe(mockConfig);
    expect(component.data())
      .toEqual(degreeOverviewList);
  });

  it('should handle updates when input data changes', () => {
    fixture.componentRef.setInput('config', mockConfig);
    fixture.componentRef.setInput('data', []);
    fixture.detectChanges();

    expect(component.data())
      .toHaveLength(0);

    const newData = [degreeOverviewList[0]];
    fixture.componentRef.setInput('data', newData);
    fixture.detectChanges();

    expect(component.data())
      .toBe(newData);
  });
});
