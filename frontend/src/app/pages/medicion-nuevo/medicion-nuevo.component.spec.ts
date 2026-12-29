import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';

import { API_BASE_URL } from '../../core/api.config';
import { MedicionBiometricaDTO } from '../../core/models/medicion.dto';
import { MedicionNuevoComponent } from './medicion-nuevo.component';

describe('MedicionNuevoComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;

  async function setup(routeParams: Record<string, string> = { id: 'pac-1' }) {
    await TestBed.configureTestingModule({
      imports: [MedicionNuevoComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap(routeParams) } }
        }
      ]
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    return TestBed.createComponent(MedicionNuevoComponent);
  }

  afterEach(() => {
    httpMock.verify();
  });

  it('precarga pacienteId desde :id, envía POST /pacientes/{id}/mediciones y navega con volver()', async () => {
    const fixture = await setup({ id: 'pac-1' });
    const navSpy = spyOn(router, 'navigate');
    fixture.detectChanges();

    const component = fixture.componentInstance;
    expect(component.pacienteId).toBe('pac-1');

    component.medicion = {
      fecha: '2026-12-20',
      pesoKg: 76.5,
      grasaPct: 17.2,
      masaMuscularKg: 35.4,
      cinturaCm: 80.5
    };
    component.guardar();

    const createReq = httpMock.expectOne(`${API_BASE_URL}/pacientes/pac-1/mediciones`);
    expect(createReq.request.method).toBe('POST');
    expect(createReq.request.body).toEqual(component.medicion);

    const creada: MedicionBiometricaDTO = {
      id: 'med-9',
      pacienteId: 'pac-1',
      ...component.medicion
    };
    createReq.flush(creada, { status: 201, statusText: 'Created' });
    fixture.detectChanges();

    expect(component.cargando).toBeFalse();
    expect(component.exito).toBe('Medición registrada correctamente.');
    expect(component.error).toBe('');
    expect(component.medicionCreada?.id).toBe('med-9');
    expect(fixture.nativeElement.textContent).toContain('Medición registrada correctamente.');

    component.volver();
    expect(navSpy).toHaveBeenCalledWith(['/pacientes', 'pac-1', 'mediciones']);
  });

  it('bloquea guardar() sin petición HTTP cuando falta pacienteId o está en blanco', async () => {
    const fixture = await setup({});
    const navSpy = spyOn(router, 'navigate');
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.guardar();

    httpMock.expectNone(`${API_BASE_URL}/pacientes//mediciones`);
    expect(component.error).toBe('ID de paciente no válido.');
    expect(component.cargando).toBeFalse();
    expect(component.exito).toBe('');

    component.pacienteId = '   ';
    component.guardar();

    expect(component.error).toBe('ID de paciente no válido.');
    expect(component.cargando).toBeFalse();

    component.volver();
    expect(navSpy).toHaveBeenCalledWith(['/pacientes']);
  });

  it('recorta pacienteId con espacios y limpia error previo al reintentar tras un 400', async () => {
    const fixture = await setup({ id: '  pac-7  ' });
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.medicion = {
      fecha: '2026-12-20',
      pesoKg: 75,
      grasaPct: 16.5
    };
    component.guardar();

    const badReq = httpMock.expectOne(`${API_BASE_URL}/pacientes/pac-7/mediciones`);
    badReq.flush('invalid', { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();

    expect(component.error).toBe('No se pudo registrar la medición. Verifica peso y grasa corporal.');
    expect(component.cargando).toBeFalse();
    expect(component.medicionCreada).toBeUndefined();

    component.guardar();
    const okReq = httpMock.expectOne(`${API_BASE_URL}/pacientes/pac-7/mediciones`);
    okReq.flush({ id: 'med-10', pacienteId: 'pac-7', ...component.medicion }, { status: 201, statusText: 'Created' });
    fixture.detectChanges();

    expect(component.error).toBe('');
    expect(component.exito).toBe('Medición registrada correctamente.');
    expect(component.medicionCreada?.id).toBe('med-10');
  });

  it('no modifica error previo cuando la consulta de route :id es válida y no hay submit', async () => {
    const fixture = await setup({ id: 'pac-3' });
    fixture.detectChanges();

    const component = fixture.componentInstance;
    expect(component.pacienteId).toBe('pac-3');
    expect(component.error).toBe('');
    expect(component.cargando).toBeFalse();
    expect(component.medicionCreada).toBeUndefined();
  });
});
