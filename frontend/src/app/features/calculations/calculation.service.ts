import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { map, Observable } from 'rxjs';
import { CalculationDto, CalculationModel } from './calculationDto';
import { toCalculationInputDto, toCalculationModel } from './calculation-mapper';

@Injectable({
  providedIn: 'root'
})
export class CalculationService {
  private readonly httpClient = inject(HttpClient);

  private readonly API_URL = '/api/v1/calculations';

  getCalculationById(id: number): Observable<CalculationModel> {
    return this.httpClient.get<CalculationDto>(`${this.API_URL}/${id}`)
      .pipe(map((calculationDto) => toCalculationModel(calculationDto)));
  }

  updateCalculation(id: number, calculation: CalculationModel): Observable<CalculationModel> {
    return this.httpClient.put<CalculationModel>(`${this.API_URL}/${id}`, toCalculationInputDto(calculation));
  }

  getTemplate(memberId: number, roleId: number): Observable<CalculationModel> {
    return this.httpClient.get<CalculationDto>(`${this.API_URL}/template/${memberId}/${roleId}`)
      .pipe(map((calculationDto) => toCalculationModel(calculationDto)));
  }

  addCalculation(calculation: CalculationModel): Observable<CalculationModel> {
    return this.httpClient.post<CalculationModel>(`${this.API_URL}`, toCalculationInputDto(calculation));
  }

  copyCalculation(calculationId: number, roleId: number): Observable<CalculationModel> {
    const params = new HttpParams()
      .set('roleId', roleId);

    return this.httpClient.get<CalculationDto>(`${this.API_URL}/${calculationId}/copy`, { params })
      .pipe(map((calculationDto) => toCalculationModel(calculationDto)));
  }

  deleteCalculation(id: number) {
    return this.httpClient.delete<void>(`${this.API_URL}/${id}`);
  }
}
