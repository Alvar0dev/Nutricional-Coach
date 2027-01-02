import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';

import { API_BASE_URL } from '../../core/api.config';
import { MedicionBiometricaDTO } from '../../core/models/medicion.dto';
import { PacienteDTO } from '../../core/models/paciente.dto';
import { RevisionDTO } from '../../core/models/revision.dto';
import { PacientesDetalleComponent } from './pacientes-detalle.component';

describe('PacientesDetalleComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;
  const baseUrl = `${API_BASE_URL}/pacientes`;
  const revisionesUrl = `${API_BASE_URL}/revisiones`;

  const pacienteDemo: PacienteDTO = {
    id: 'pac-1',
    nombre: 'Elena',
    apellidos: 'Navarro Gil',
    email: 'elena@example.com'
  };

  function flushResumenVacio(pacienteId = 'pac-1'): void {
    httpMock.expectOne(`${baseUrl}/${pacienteId}/mediciones`).flush([]);
    httpMock.expectOne(revisionesUrl).flush([]);
  }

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
    flushResumenVacio('pac-1');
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
    flushResumenVacio('pac-1');
    expect(fixtureTrim.componentInstance.paciente?.id).toBe('pac-1');
  });

  it('muestra error cuando falla la consulta de paciente (404)', async () => {
    const fixture = await setup({ id: 'pac-404' });
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}/pac-404`).flush('not found', { status: 404, statusText: 'Not Found' });
    httpMock.expectNone(`${baseUrl}/pac-404/mediciones`);
    httpMock.expectNone(revisionesUrl);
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
    flushResumenVacio('pac-1');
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
    flushResumenVacio('pac-1');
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

  it('muestra el resumen ordenado de las 3 últimas mediciones y revisiones del paciente y navega al detalle de revisión', async () => {
    const fixture = await setup({ id: 'pac-1' });
    const navSpy = spyOn(router, 'navigate');
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}/pac-1`).flush(pacienteDemo);

    const mediciones: MedicionBiometricaDTO[] = [
      { id: 'm-1', pacienteId: 'pac-1', fecha: '2026-09-01', pesoKg: 74, grasaPct: 20 },
      { id: 'm-4', pacienteId: 'pac-1', fecha: '2026-12-01', pesoKg: 70.5, grasaPct: 16.5, masaMuscularKg: 35.2, cinturaCm: 78 },
      { id: 'm-2', pacienteId: 'pac-1', fecha: '2026-10-01', pesoKg: 73, grasaPct: 19 },
      { id: 'm-3', pacienteId: 'pac-1', fecha: '2026-11-01', pesoKg: 71.5, grasaPct: 17.5 }
    ];
    const revisiones: RevisionDTO[] = [
      { id: 'r-otro', pacienteId: 'pac-otro', fechaRevision: '2026-12-20', pdfUrl: '/tmp/otro.pdf' },
      { id: 'r-1', pacienteId: 'pac-1', fechaRevision: '2026-09-15', deltaPeso: 0.8, deltaGrasa: -0.4 },
      { id: 'r-4', pacienteId: 'pac-1', fechaRevision: '2026-12-15', deltaPeso: -1.2, deltaGrasa: 0, deltaMusculo: 0.5, pdfUrl: '/tmp/r4.pdf' },
      { id: 'r-2', pacienteId: 'pac-1', fechaRevision: '2026-10-15', deltaPeso: -0.5, deltaGrasa: -0.5 },
      { id: 'r-3', pacienteId: 'pac-1', fechaRevision: '2026-11-15', deltaPeso: -0.7, deltaGrasa: -0.6, pdfUrl: '/tmp/r3.pdf' }
    ];

    httpMock.expectOne(`${baseUrl}/pac-1/mediciones`).flush(mediciones);
    httpMock.expectOne(revisionesUrl).flush(revisiones);
    fixture.detectChanges();

    const seccionMed = fixture.nativeElement.querySelector('.resumen-mediciones') as HTMLElement;
    expect(seccionMed).not.toBeNull();
    expect(seccionMed.textContent).toContain('4');
    expect(seccionMed.querySelector('.ultima-medicion')?.textContent).toContain('2026-12-01');
    expect(seccionMed.querySelector('.ultima-medicion')?.textContent).toContain('70.5 kg');
    const filasMed = Array.from(seccionMed.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filasMed.length).toBe(3);
    expect(filasMed[0].textContent).toContain('2026-12-01');
    expect(filasMed[1].textContent).toContain('2026-11-01');
    expect(filasMed[2].textContent).toContain('2026-10-01');
    expect(seccionMed.textContent).not.toContain('2026-09-01');

    const seccionRev = fixture.nativeElement.querySelector('.resumen-revisiones') as HTMLElement;
    expect(seccionRev).not.toBeNull();
    expect(seccionRev.textContent).toContain('4');
    expect(seccionRev.textContent).not.toContain('r-otro');
    const filasRev = Array.from(seccionRev.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filasRev.length).toBe(3);
    expect(filasRev[0].textContent).toContain('2026-12-15');
    expect(filasRev[0].textContent).toContain('-1.2');
    expect(filasRev[0].textContent).toContain('+0.5');
    expect(filasRev[0].textContent).toContain('Disponible');
    expect(filasRev[1].textContent).toContain('2026-11-15');
    expect(filasRev[2].textContent).toContain('2026-10-15');
    expect(filasRev[2].textContent).toContain('Pendiente');
    expect(seccionRev.textContent).not.toContain('2026-09-15');

    const verRevBtn = filasRev[0].querySelector('.btn-ver-revision') as HTMLButtonElement;
    expect(verRevBtn).not.toBeNull();
    verRevBtn.click();
    expect(navSpy).toHaveBeenCalledWith(['/revisiones', 'r-4']);
  });

  it('muestra mensajes vacíos diferenciados cuando no hay mediciones ni revisiones para el paciente', async () => {
    const fixture = await setup({ id: 'pac-1' });
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}/pac-1`).flush(pacienteDemo);
    httpMock.expectOne(`${baseUrl}/pac-1/mediciones`).flush([]);
    httpMock.expectOne(revisionesUrl).flush([
      { id: 'r-otro', pacienteId: 'pac-otro', fechaRevision: '2026-12-20' }
    ]);
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('Sin mediciones registradas.');
    expect(texto).toContain('Sin revisiones registradas.');
  });

  it('mantiene visible la ficha y la sección hermana si falla la carga de mediciones o revisiones', async () => {
    const fixture = await setup({ id: 'pac-1' });
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}/pac-1`).flush(pacienteDemo);
    httpMock.expectOne(`${baseUrl}/pac-1/mediciones`).flush('error', { status: 500, statusText: 'Server Error' });
    httpMock.expectOne(revisionesUrl).flush([
      { id: 'r-1', pacienteId: 'pac-1', fechaRevision: '2026-12-15', deltaPeso: 0.4 }
    ]);
    fixture.detectChanges();

    let texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('Elena Navarro Gil');
    expect(texto).toContain('No se pudieron cargar las mediciones.');
    expect(texto).toContain('2026-12-15');
    expect(texto).toContain('+0.4');

    fixture.componentInstance.cargar('pac-1');
    httpMock.expectOne(`${baseUrl}/pac-1`).flush(pacienteDemo);
    httpMock.expectOne(`${baseUrl}/pac-1/mediciones`).flush([
      { id: 'm-1', pacienteId: 'pac-1', fecha: '2026-12-10', pesoKg: 68, grasaPct: 15 }
    ]);
    httpMock.expectOne(revisionesUrl).flush('error', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('No se pudieron cargar las revisiones.');
    expect(texto).toContain('2026-12-10');
    expect(texto).toContain('68 kg');
  });
});
