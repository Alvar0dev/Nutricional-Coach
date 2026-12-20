import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';

import { API_BASE_URL } from '../../core/api.config';
import { MedicionBiometricaDTO } from '../../core/models/medicion.dto';
import { RevisionDTO } from '../../core/models/revision.dto';
import { RevisionesNuevoComponent } from './revisiones-nuevo.component';

describe('RevisionesNuevoComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;

  const medicionesDemo: MedicionBiometricaDTO[] = [
    {
      id: 'med-1',
      pacienteId: 'pac-1',
      fecha: '2026-11-15',
      pesoKg: 80.25,
      grasaPct: 20.5,
      masaMuscularKg: undefined
    },
    {
      id: 'med-2',
      pacienteId: 'pac-1',
      fecha: '2026-12-15',
      pesoKg: 78.6,
      grasaPct: 19.15,
      masaMuscularKg: 35.45
    }
  ];

  async function setup(routeParams: Record<string, string> = { id: 'pac-1' }) {
    await TestBed.configureTestingModule({
      imports: [RevisionesNuevoComponent],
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
    return TestBed.createComponent(RevisionesNuevoComponent);
  }

  afterEach(() => {
    httpMock.verify();
  });

  it('precarga pacienteId desde la ruta y carga sus mediciones biométricas', async () => {
    const fixture = await setup({ id: 'pac-1' });
    fixture.detectChanges();

    const medReq = httpMock.expectOne(`${API_BASE_URL}/pacientes/pac-1/mediciones`);
    expect(medReq.request.method).toBe('GET');
    medReq.flush(medicionesDemo);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    expect(component.revision.pacienteId).toBe('pac-1');
    expect(component.mediciones.length).toBe(2);
    expect(fixture.nativeElement.querySelector('#medicionAnteriorSelect')).not.toBeNull();
  });

  it('recalcula deltaPeso, deltaGrasa y deltaMusculo con redondeo y fallback 0 en masaMuscularKg', async () => {
    const fixture = await setup({});
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.mediciones = medicionesDemo;
    component.revision.medicionAnteriorId = 'med-1';
    component.revision.medicionActualId = 'med-2';

    component.recalcularDeltas();

    expect(component.revision.deltaPeso).toBe(-1.65);
    expect(component.revision.deltaGrasa).toBe(-1.35);
    expect(component.revision.deltaMusculo).toBe(35.45);
  });

  it('valida pacienteId obligatorio sin enviar petición HTTP', async () => {
    const fixture = await setup({});
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.revision.pacienteId = '   ';
    component.guardar();

    expect(component.error).toBe('El ID del paciente es obligatorio.');
    expect(component.cargando).toBeFalse();
  });

  it('envía POST /pacientes/{id}/revisiones con pacienteId recortado, muestra éxito y navega', async () => {
    const fixture = await setup({});
    const navSpy = spyOn(router, 'navigate');
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.revision.pacienteId = '  pac-9  ';
    component.revision.ajustesDieta = '2200 kcal';
    component.revision.fechaRevision = '';

    component.guardar();

    const createReq = httpMock.expectOne(`${API_BASE_URL}/pacientes/pac-9/revisiones`);
    expect(createReq.request.method).toBe('POST');
    expect(createReq.request.body.pacienteId).toBe('pac-9');
    expect(createReq.request.body.fechaRevision).toBeUndefined();

    const creada: RevisionDTO = {
      id: 'rev-99',
      pacienteId: 'pac-9',
      deltaPeso: -1.2,
      deltaGrasa: -0.8,
      deltaMusculo: 0.3,
      ajustesDieta: '2200 kcal'
    };
    createReq.flush(creada, { status: 201, statusText: 'Created' });
    fixture.detectChanges();

    expect(component.cargando).toBeFalse();
    expect(component.exito).toBe('Revisión mensual creada correctamente.');
    expect(component.revisionCreada?.id).toBe('rev-99');
    expect(fixture.nativeElement.textContent).toContain('Deltas registrados');

    component.verDetalleCreada();
    component.volver();
    expect(navSpy).toHaveBeenCalledWith(['/revisiones', 'rev-99']);
    expect(navSpy).toHaveBeenCalledWith(['/revisiones']);
  });

  it('muestra error cuando falla la creación de la revisión', async () => {
    const fixture = await setup({});
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.revision.pacienteId = 'pac-9';
    component.guardar();

    httpMock
      .expectOne(`${API_BASE_URL}/pacientes/pac-9/revisiones`)
      .flush('error', { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();

    expect(component.error).toBe('No se pudo crear la revisión mensual.');
    expect(component.cargando).toBeFalse();
    expect(component.revisionCreada).toBeUndefined();
  });
});
