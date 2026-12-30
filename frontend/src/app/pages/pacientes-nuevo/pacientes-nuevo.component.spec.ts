import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';

import { API_BASE_URL } from '../../core/api.config';
import { PacienteDTO } from '../../core/models/paciente.dto';
import { PacientesNuevoComponent } from './pacientes-nuevo.component';

describe('PacientesNuevoComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;
  const baseUrl = `${API_BASE_URL}/pacientes`;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PacientesNuevoComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('integra app-paciente-form, envía POST /pacientes y muestra éxito con el ID creado', () => {
    const fixture = TestBed.createComponent(PacientesNuevoComponent);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.paciente = {
      nombre: 'Laura',
      apellidos: 'Sánchez',
      email: 'laura@example.com',
      telefono: '600999888',
      objetivo: 'Resistencia'
    };
    fixture.detectChanges();

    const submitBtn = fixture.nativeElement.querySelector('button[type="submit"]') as HTMLButtonElement;
    expect(submitBtn.textContent?.trim()).toBe('Dar de alta');

    component.guardar();

    const postReq = httpMock.expectOne(baseUrl);
    expect(postReq.request.method).toBe('POST');
    expect(postReq.request.body).toEqual(component.paciente);

    const creado: PacienteDTO = {
      id: 'pac-42',
      ...component.paciente,
      fechaAlta: '2026-12-29'
    };
    postReq.flush(creado, { status: 201, statusText: 'Created' });
    fixture.detectChanges();

    expect(component.cargando).toBeFalse();
    expect(component.error).toBe('');
    expect(component.pacienteCreado?.id).toBe('pac-42');
    expect(component.exito).toBe('Paciente dado de alta (ID: pac-42)');
    expect(fixture.nativeElement.textContent).toContain('Paciente dado de alta (ID: pac-42)');
  });

  it('muestra error legible ante 400 Bad Request y limpia el error al reintentar con éxito', () => {
    const fixture = TestBed.createComponent(PacientesNuevoComponent);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.paciente.nombre = '';
    component.guardar();

    httpMock.expectOne(baseUrl).flush('Bad request', { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();

    expect(component.error).toBe('No se pudo dar de alta el paciente. Verifica nombre y email.');
    expect(component.cargando).toBeFalse();
    expect(component.exito).toBe('');
    expect(component.pacienteCreado).toBeUndefined();
    expect(fixture.nativeElement.textContent).toContain(
      'No se pudo dar de alta el paciente. Verifica nombre y email.'
    );

    component.paciente.nombre = 'Laura';
    component.paciente.email = 'laura@example.com';
    component.guardar();

    httpMock.expectOne(baseUrl).flush({ ...component.paciente }, { status: 201, statusText: 'Created' });
    fixture.detectChanges();

    expect(component.error).toBe('');
    expect(component.exito).toBe('Paciente dado de alta (ID: -)');
  });

  it('navega al listado de pacientes al cancelar en el formulario o pulsar Ver listado', () => {
    const navSpy = spyOn(router, 'navigate');
    const fixture = TestBed.createComponent(PacientesNuevoComponent);
    fixture.detectChanges();

    const botones = Array.from(fixture.nativeElement.querySelectorAll('button')) as HTMLButtonElement[];
    const cancelarBtn = botones.find((b) => b.textContent?.trim() === 'Cancelar');
    expect(cancelarBtn).toBeDefined();
    cancelarBtn!.click();

    expect(navSpy).toHaveBeenCalledWith(['/pacientes']);
  });
});
