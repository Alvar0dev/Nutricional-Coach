import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API_BASE_URL } from '../api.config';
import { PacienteDTO } from '../models/paciente.dto';
import { PacienteService } from './paciente.service';

describe('PacienteService (S1, S2, S3, S4, updatePatient)', () => {
  let service: PacienteService;
  let httpMock: HttpTestingController;
  const baseUrl = `${API_BASE_URL}/pacientes`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), PacienteService]
    });
    service = TestBed.inject(PacienteService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('S1: crear() envía POST /pacientes y recibe 201 con PacienteDTO', () => {
    const entrada: Omit<PacienteDTO, 'id' | 'fechaAlta'> = {
      nombre: 'Ana',
      apellidos: 'García',
      email: 'ana@example.com'
    };
    const creado: PacienteDTO = { ...entrada, id: 'p-1', fechaAlta: '2026-11-10' };

    service.crear(entrada).subscribe((res) => {
      expect(res).toEqual(creado);
    });

    const req = httpMock.expectOne(baseUrl);
    expect(req.request.method).toBe('POST');
    req.flush(creado, { status: 201, statusText: 'Created' });
  });

  it('S2: listar() usa page=1 y size=10 por defecto y soporta paginación explícita', () => {
    const lista: PacienteDTO[] = [
      { id: 'p-1', nombre: 'Ana', apellidos: 'García', email: 'ana@example.com' }
    ];

    service.listar().subscribe((res) => {
      expect(res.length).toBe(1);
      expect(res[0].id).toBe('p-1');
    });

    const reqDefault = httpMock.expectOne(`${baseUrl}?page=1&size=10`);
    expect(reqDefault.request.method).toBe('GET');
    reqDefault.flush(lista, { status: 200, statusText: 'OK' });

    service.listar(2, 20).subscribe((res) => {
      expect(res.length).toBe(0);
    });

    const reqCustom = httpMock.expectOne(`${baseUrl}?page=2&size=20`);
    expect(reqCustom.request.method).toBe('GET');
    reqCustom.flush([], { status: 200, statusText: 'OK' });
  });

  it('S3: obtenerPorId() recibe 200 cuando existe y 404 cuando no existe', () => {
    const paciente: PacienteDTO = {
      id: 'p-1',
      nombre: 'Ana',
      apellidos: 'García',
      email: 'ana@example.com'
    };

    service.obtenerPorId('p-1').subscribe((res) => {
      expect(res).toEqual(paciente);
    });
    const req200 = httpMock.expectOne(`${baseUrl}/p-1`);
    expect(req200.request.method).toBe('GET');
    req200.flush(paciente, { status: 200, statusText: 'OK' });

    let statusError = 0;
    service.obtenerPorId('inexistente').subscribe({
      next: () => fail('Debería fallar con 404'),
      error: (err: HttpErrorResponse) => {
        statusError = err.status;
      }
    });
    const req404 = httpMock.expectOne(`${baseUrl}/inexistente`);
    req404.flush('Not found', { status: 404, statusText: 'Not Found' });
    expect(statusError).toBe(404);
  });

  it('S4: eliminar() envía DELETE /pacientes/{id} y maneja 204 y 404', () => {
    let completado = false;
    service.eliminar('p-1').subscribe(() => {
      completado = true;
    });
    const req204 = httpMock.expectOne(`${baseUrl}/p-1`);
    expect(req204.request.method).toBe('DELETE');
    req204.flush(null, { status: 204, statusText: 'No Content' });
    expect(completado).toBeTrue();

    let statusError = 0;
    service.eliminar('p-404').subscribe({
      next: () => fail('Debería fallar con 404'),
      error: (err: HttpErrorResponse) => {
        statusError = err.status;
      }
    });
    const req404 = httpMock.expectOne(`${baseUrl}/p-404`);
    req404.flush('Not found', { status: 404, statusText: 'Not Found' });
    expect(statusError).toBe(404);
  });

  it('updatePatient: actualizar() envía PUT /pacientes/{id} y maneja 200, 400 y 404', () => {
    const cambios: Omit<PacienteDTO, 'id' | 'fechaAlta'> = {
      nombre: 'Ana María',
      apellidos: 'García López',
      email: 'anamaria@example.com',
      telefono: '600111222',
      objetivo: 'Ganar masa'
    };
    const actualizado: PacienteDTO = { ...cambios, id: 'p-1', fechaAlta: '2026-11-10' };

    service.actualizar('p-1', cambios).subscribe((res) => {
      expect(res).toEqual(actualizado);
    });
    const req200 = httpMock.expectOne(`${baseUrl}/p-1`);
    expect(req200.request.method).toBe('PUT');
    expect(req200.request.body).toEqual(cambios);
    req200.flush(actualizado, { status: 200, statusText: 'OK' });

    let errorStatus = 0;
    service.actualizar('p-404', cambios).subscribe({
      next: () => fail('Debería fallar con 404'),
      error: (err: HttpErrorResponse) => {
        errorStatus = err.status;
      }
    });
    const req404 = httpMock.expectOne(`${baseUrl}/p-404`);
    req404.flush('Not found', { status: 404, statusText: 'Not Found' });
    expect(errorStatus).toBe(404);

    let badRequestStatus = 0;
    service.actualizar('p-1', { ...cambios, nombre: '' }).subscribe({
      next: () => fail('Debería fallar con 400'),
      error: (err: HttpErrorResponse) => {
        badRequestStatus = err.status;
      }
    });
    const req400 = httpMock.expectOne(`${baseUrl}/p-1`);
    req400.flush('Bad request', { status: 400, statusText: 'Bad Request' });
    expect(badRequestStatus).toBe(400);
  });
});
