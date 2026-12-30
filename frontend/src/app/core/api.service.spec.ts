import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API_BASE_URL } from './api.config';
import { ApiService } from './api.service';

describe('ApiService', () => {
  let service: ApiService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), ApiService]
    });
    service = TestBed.inject(ApiService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('get() envía GET componiendo API_BASE_URL + path', () => {
    const mockResp = { ok: true };
    service.get<{ ok: boolean }>('/pacientes/p-1').subscribe((res) => {
      expect(res).toEqual(mockResp);
    });

    const req = httpMock.expectOne(`${API_BASE_URL}/pacientes/p-1`);
    expect(req.request.method).toBe('GET');
    req.flush(mockResp);
  });

  it('post() envía POST con el body recibido', () => {
    const payload = { nombre: 'Ana', email: 'ana@example.com' };
    service.post<typeof payload>('/pacientes', payload).subscribe((res) => {
      expect(res).toEqual(payload);
    });

    const req = httpMock.expectOne(`${API_BASE_URL}/pacientes`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(payload);
    req.flush(payload);
  });

  it('patch() envía PATCH con el body recibido', () => {
    const payload = { feedbackPaciente: 'Todo correcto' };
    service.patch<typeof payload>('/recordatorios/rec-1', payload).subscribe((res) => {
      expect(res).toEqual(payload);
    });

    const req = httpMock.expectOne(`${API_BASE_URL}/recordatorios/rec-1`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual(payload);
    req.flush(payload);
  });

  it('delete() envía DELETE a API_BASE_URL + path', () => {
    let completed = false;
    service.delete('/pacientes/p-1').subscribe({
      complete: () => {
        completed = true;
      }
    });

    const req = httpMock.expectOne(`${API_BASE_URL}/pacientes/p-1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
    expect(completed).toBeTrue();
  });
});
