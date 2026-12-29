import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';

import { API_BASE_URL } from '../../core/api.config';
import { PacienteDTO } from '../../core/models/paciente.dto';
import { PacientesDetalleComponent } from './pacientes-detalle.component';

describe('PacientesDetalleComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;
  const baseUrl = `${API_BASE_URL}/pacientes`;

  const pacienteDemo: PacienteDTO = {
    id: 'pac-1',
    nombre: 'Elena',
    apellidos: 'Navarro Gil',
    email: 'elena@example.com'
  };

  async function setup(routeParams: Record<string, string> = { id: 'pac-1' }) {
    await TestBed.configureTestingModule({
      imports: [PacientesDetalleComponent],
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
    return TestBed.createComponent(PacientesDetalleComponent);
  }

  afterEach(() => {
    httpMock.verify();
  });

  it('carga GET /pacientes/{id} y renderiza datos y fallbacks "-" para campos opcionales', async () => {
    const fixture = await setup({ id: 'pac-1' });
    fixture.detectChanges();

    const getReq = httpMock.expectOne(`${baseUrl}/pac-1`);
    expect(getReq.request.method).toBe('GET');
    getReq.flush(pacienteDemo);
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('Elena Navarro Gil');
    expect(texto).toContain('elena@example.com');
    expect(texto).toContain('-');
    expect(fixture.componentInstance.cargando).toBeFalse();
  });

  it('muestra "ID de paciente no válido." sin HTTP cuando falta :id o está en blanco y recorta espacios', async () => {
    const fixtureMissing = await setup({});
    fixtureMissing.detectChanges();

    expect(fixtureMissing.componentInstance.error).toBe('ID de paciente no válido.');
    expect(fixtureMissing.nativeElement.textContent).toContain('ID de paciente no válido.');

    httpMock.verify();
    TestBed.resetTestingModule();
    const fixtureBlank = await setup({ id: '   ' });
    fixtureBlank.detectChanges();

    httpMock.expectNone(`${baseUrl}/   `);
    expect(fixtureBlank.componentInstance.error).toBe('ID de paciente no válido.');

    httpMock.verify();
    TestBed.resetTestingModule();
    const fixtureTrim = await setup({ id: '  pac-1  ' });
    fixtureTrim.detectChanges();

    httpMock.expectOne(`${baseUrl}/pac-1`).flush(pacienteDemo);
    expect(fixtureTrim.componentInstance.paciente?.id).toBe('pac-1');
  });

  it('muestra error cuando falla la consulta de paciente (404)', async () => {
    const fixture = await setup({ id: 'pac-404' });
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}/pac-404`).flush('not found', { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    const component = fixture.componentInstance;
    expect(component.error).toBe('No se encontró el paciente.');
    expect(component.cargando).toBeFalse();
    expect(fixture.nativeElement.textContent).toContain('No se encontró el paciente.');
  });

  it('ejecuta soft-delete (DELETE) tras confirmar, cancela si confirm() es false y maneja error 404/500', async () => {
    const fixture = await setup({ id: 'pac-1' });
    const navSpy = spyOn(router, 'navigate');
    const confirmSpy = spyOn(window, 'confirm').and.returnValue(false);
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}/pac-1`).flush(pacienteDemo);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.eliminar();
    httpMock.expectNone(`${baseUrl}/pac-1`);

    confirmSpy.and.returnValue(true);
    component.eliminar();
    httpMock
      .expectOne(`${baseUrl}/pac-1`)
      .flush('not found', { status: 404, statusText: 'Not Found' });
    expect(component.errorEliminar).toBe('Paciente no encontrado.');
    expect(component.eliminando).toBeFalse();

    component.eliminar();
    httpMock
      .expectOne(`${baseUrl}/pac-1`)
      .flush('error', { status: 500, statusText: 'Server Error' });
    expect(component.errorEliminar).toBe('No se pudo eliminar el paciente.');

    component.eliminar();
    const delReq = httpMock.expectOne(`${baseUrl}/pac-1`);
    expect(delReq.request.method).toBe('DELETE');
    delReq.flush(null, { status: 204, statusText: 'No Content' });

    expect(component.eliminando).toBeFalse();
    expect(navSpy).toHaveBeenCalledWith(['/pacientes']);
  });

  it('navega a editar, mediciones, nueva revisión y volver solo cuando hay paciente cargado', async () => {
    const fixture = await setup({ id: 'pac-1' });
    const navSpy = spyOn(router, 'navigate');
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}/pac-1`).flush(pacienteDemo);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.irEditar();
    component.irMediciones();
    component.irNuevaRevision();
    component.volver();

    expect(navSpy).toHaveBeenCalledWith(['/pacientes', 'pac-1', 'editar']);
    expect(navSpy).toHaveBeenCalledWith(['/pacientes', 'pac-1', 'mediciones']);
    expect(navSpy).toHaveBeenCalledWith(['/pacientes', 'pac-1', 'revisiones', 'nueva']);
    expect(navSpy).toHaveBeenCalledWith(['/pacientes']);
  });
});
