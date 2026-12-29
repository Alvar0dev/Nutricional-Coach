import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';

import { API_BASE_URL } from '../../core/api.config';
import { MedicionBiometricaDTO } from '../../core/models/medicion.dto';
import { MedicionesListComponent } from './mediciones-list.component';

describe('MedicionesListComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;

  const medicionesDemo: MedicionBiometricaDTO[] = [
    {
      id: 'med-1',
      pacienteId: 'pac-1',
      fecha: '2026-12-01',
      pesoKg: 78.4,
      grasaPct: 18.2,
      masaMuscularKg: 35.1,
      cinturaCm: 82
    },
    {
      id: 'med-2',
      pacienteId: 'pac-1',
      fecha: '2026-12-15',
      pesoKg: 77.6,
      grasaPct: 17.8
    }
  ];

  async function setup(routeParams: Record<string, string> = { id: 'pac-1' }) {
    await TestBed.configureTestingModule({
      imports: [MedicionesListComponent],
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
    return TestBed.createComponent(MedicionesListComponent);
  }

  afterEach(() => {
    httpMock.verify();
  });

  it('carga GET /pacientes/{id}/mediciones, renderiza mediciones con fallbacks "-" y soporta lista vacía', async () => {
    const fixture = await setup({ id: 'pac-1' });
    fixture.detectChanges();

    const listReq = httpMock.expectOne(`${API_BASE_URL}/pacientes/pac-1/mediciones`);
    expect(listReq.request.method).toBe('GET');
    listReq.flush(medicionesDemo);
    fixture.detectChanges();

    const filas = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filas.length).toBe(2);
    expect(filas[0].textContent).toContain('78.4');
    expect(filas[0].textContent).toContain('82');
    expect(filas[1].textContent).toContain('77.6');
    expect(filas[1].textContent).toContain('-');

    fixture.componentInstance.cargar('pac-1');
    httpMock.expectOne(`${API_BASE_URL}/pacientes/pac-1/mediciones`).flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('table')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('No hay mediciones registradas para este paciente.');
  });

  it('muestra "ID de paciente no válido." sin petición HTTP cuando falta :id en la ruta', async () => {
    const fixture = await setup({});
    fixture.detectChanges();

    httpMock.expectNone(`${API_BASE_URL}/pacientes//mediciones`);
    const component = fixture.componentInstance;
    expect(component.error).toBe('ID de paciente no válido.');
    expect(component.cargando).toBeFalse();
    expect(fixture.nativeElement.textContent).toContain('ID de paciente no válido.');
  });

  it('muestra error y desactiva cargando cuando falla la consulta de mediciones', async () => {
    const fixture = await setup({ id: 'pac-1' });
    fixture.detectChanges();

    httpMock
      .expectOne(`${API_BASE_URL}/pacientes/pac-1/mediciones`)
      .flush('error', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    const component = fixture.componentInstance;
    expect(component.error).toBe('No se pudieron cargar las mediciones del paciente.');
    expect(component.cargando).toBeFalse();
    expect(fixture.nativeElement.textContent).toContain('No se pudieron cargar las mediciones del paciente.');
  });

  it('navega a nueva medición y vuelve al listado de pacientes', async () => {
    const fixture = await setup({ id: 'pac-1' });
    const navSpy = spyOn(router, 'navigate');
    fixture.detectChanges();

    httpMock.expectOne(`${API_BASE_URL}/pacientes/pac-1/mediciones`).flush(medicionesDemo);
    fixture.detectChanges();

    fixture.componentInstance.irNuevo();
    fixture.componentInstance.volver();

    expect(navSpy).toHaveBeenCalledWith(['/pacientes', 'pac-1', 'mediciones', 'nueva']);
    expect(navSpy).toHaveBeenCalledWith(['/pacientes']);
  });
});
