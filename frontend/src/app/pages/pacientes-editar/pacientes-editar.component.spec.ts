import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';

import { API_BASE_URL } from '../../core/api.config';
import { PacienteDTO } from '../../core/models/paciente.dto';
import { PacientesEditarComponent } from './pacientes-editar.component';

describe('PacientesEditarComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;
  const baseUrl = `${API_BASE_URL}/pacientes`;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PacientesEditarComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: 'p-1' }) } }
        }
      ]
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('carga los datos del paciente y envía PUT al guardar', () => {
    const navigateSpy = spyOn(router, 'navigate');
    const fixture = TestBed.createComponent(PacientesEditarComponent);
    fixture.detectChanges();

    const getReq = httpMock.expectOne(`${baseUrl}/p-1`);
    expect(getReq.request.method).toBe('GET');
    const inicial: PacienteDTO = {
      id: 'p-1',
      nombre: 'Ana',
      apellidos: 'García',
      email: 'ana@example.com',
      telefono: '600000001',
      objetivo: 'Definición',
      fechaAlta: '2026-11-10'
    };
    getReq.flush(inicial);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.paciente.nombre = 'Ana María';
    component.paciente.objetivo = 'Mantenimiento';
    component.guardar();

    const putReq = httpMock.expectOne(`${baseUrl}/p-1`);
    expect(putReq.request.method).toBe('PUT');
    expect(putReq.request.body).toEqual({
      nombre: 'Ana María',
      apellidos: 'García',
      email: 'ana@example.com',
      telefono: '600000001',
      objetivo: 'Mantenimiento'
    });
    putReq.flush({ ...inicial, nombre: 'Ana María', objetivo: 'Mantenimiento' });

    expect(navigateSpy).toHaveBeenCalledWith(['/pacientes', 'p-1']);
  });

  it('muestra error legible cuando el backend responde 404 al actualizar', () => {
    const fixture = TestBed.createComponent(PacientesEditarComponent);
    fixture.detectChanges();

    const getReq = httpMock.expectOne(`${baseUrl}/p-1`);
    getReq.flush({
      id: 'p-1',
      nombre: 'Ana',
      apellidos: 'García',
      email: 'ana@example.com'
    });

    const component = fixture.componentInstance;
    component.guardar();

    const putReq = httpMock.expectOne(`${baseUrl}/p-1`);
    putReq.flush(
      new HttpErrorResponse({ status: 404, statusText: 'Not Found' }).message,
      { status: 404, statusText: 'Not Found' }
    );

    expect(component.error).toContain('no encontrado');
    expect(component.guardando).toBeFalse();
  });

  it('muestra error de validación cuando el backend responde 400 al actualizar', () => {
    const fixture = TestBed.createComponent(PacientesEditarComponent);
    fixture.detectChanges();

    const getReq = httpMock.expectOne(`${baseUrl}/p-1`);
    getReq.flush({
      id: 'p-1',
      nombre: 'Ana',
      apellidos: 'García',
      email: 'ana@example.com'
    });

    const component = fixture.componentInstance;
    component.paciente.nombre = '';
    component.guardar();

    const putReq = httpMock.expectOne(`${baseUrl}/p-1`);
    putReq.flush('Bad request', { status: 400, statusText: 'Bad Request' });

    expect(component.error).toContain('nombre y email');
    expect(component.guardando).toBeFalse();
  });

  it('vuelve al listado cuando falla la carga inicial con 404', () => {
    const navigateSpy = spyOn(router, 'navigate');
    const fixture = TestBed.createComponent(PacientesEditarComponent);
    fixture.detectChanges();

    const getReq = httpMock.expectOne(`${baseUrl}/p-1`);
    getReq.flush('Not found', { status: 404, statusText: 'Not Found' });

    fixture.componentInstance.cancelar();

    expect(navigateSpy).toHaveBeenCalledWith(['/pacientes']);
  });
});
