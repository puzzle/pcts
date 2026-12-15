import { TestBed } from '@angular/core/testing';
import { CalculationService } from './calculation.service';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { calculation1, calculationModel1 } from '../../shared/test/test-data';
import { CalculationDto, CalculationModel } from './calculationDto';
import { toCalculationModel } from './calculation-mapper';

jest.mock('./calculation-mapper');

describe('CalculationService', () => {
  let httpMock: HttpTestingController;
  let service: CalculationService;
  const API_URL = '/api/v1/calculations';

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [CalculationService,
        provideHttpClient(),
        provideHttpClientTesting()]
    })
      .compileComponents();

    service = TestBed.inject(CalculationService);
    httpMock = TestBed.inject(HttpTestingController);

    jest.clearAllMocks();
  });

  it('should be created', () => {
    expect(service)
      .toBeTruthy();
  });

  describe('Calculation CRUD endpoints', () => {
    it('should call httpClient.get with the correct URL and return the Calculation with the correct id', () => {
      const mockCalculation: CalculationModel = calculationModel1;

      service.getCalculationById(1)
        .subscribe((calc) => {
          expect(calc)
            .toEqual(mockCalculation);
        });

      const req = httpMock.expectOne(`${API_URL}/1`);
      expect(req.request.method)
        .toBe('GET');
      req.flush(mockCalculation);
    });

    it('should call httpClient.post with the correct URL and body and return the created Calculation', () => {
      const mockCalculation: CalculationModel = calculationModel1;

      service.addCalculation(calculationModel1)
        .subscribe((calc) => {
          expect(calc)
            .toEqual(mockCalculation);
        });

      const req = httpMock.expectOne(API_URL);
      expect(req.request.method)
        .toBe('POST');
      req.flush(mockCalculation);
    });

    it('should call httpClient.put with the correct URL and body and return the updated Calculation', () => {
      const mockCalculation: CalculationModel = calculationModel1;

      service.updateCalculation(2, calculationModel1)
        .subscribe((calc) => {
          expect(calc)
            .toEqual(mockCalculation);
        });
      const req = httpMock.expectOne(`${API_URL}/2`);
      expect(req.request.method)
        .toBe('PUT');
      req.flush(mockCalculation);
    });

    it('should call httpClient.delete with the correct URL', () => {
      const nextSpy = jest.fn();

      service.deleteCalculation(1)
        .subscribe(nextSpy);

      const req = httpMock.expectOne(`${API_URL}/1`);
      expect(req.request.method)
        .toBe('DELETE');
      req.flush(null);

      expect(nextSpy)
        .toHaveBeenCalledTimes(1);
    });
  });

  describe('Copy Calculation endpoint', () => {
    it('should call httpClient.get with the correct URL and return the copied Calculation', () => {
      const mockCalculation: CalculationModel = calculationModel1;
      const mockCalculationDto: CalculationDto = calculation1;

      jest.mocked(toCalculationModel)
        .mockReturnValue(mockCalculation);

      service.copyCalculation(1, 1)
        .subscribe((calc) => {
          expect(calc)
            .toEqual(mockCalculation);
        });

      const req = httpMock.expectOne(`${API_URL}/${calculation1.id}/copy?roleId=1`);
      expect(req.request.method)
        .toBe('GET');
      req.flush(mockCalculationDto);

      expect(toCalculationModel)
        .toHaveBeenCalledTimes(1);
      expect(toCalculationModel)
        .toHaveBeenCalledWith(mockCalculationDto);
    });
  });

  describe('Template endpoint', () => {
    it('should call httpClient.get with the correct URL and return the template Calculation', () => {
      const mockCalculation: CalculationModel = calculationModel1;
      const mockCalculationDto: CalculationDto = calculation1;

      jest.mocked(toCalculationModel)
        .mockReturnValue(mockCalculation);

      service.getTemplate(1, 2)
        .subscribe((calc) => {
          expect(calc)
            .toEqual(mockCalculation);
        });

      const req = httpMock.expectOne(`${API_URL}/template/1/2`);
      expect(req.request.method)
        .toBe('GET');
      req.flush(mockCalculationDto);

      expect(toCalculationModel)
        .toHaveBeenCalledTimes(1);
      expect(toCalculationModel)
        .toHaveBeenCalledWith(mockCalculationDto);
    });
  });
});
