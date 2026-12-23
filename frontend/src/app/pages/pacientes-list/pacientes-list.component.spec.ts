import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';

import { API_BASE_URL } from '../../core/api.config';
import { PacienteDTO } from '../../core/models/paciente.dto';
import { PacientesListComponent } from './pacientes-list.component';

describe('PacientesListComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;
  const listUrl = `${API_BASE_URL}/pacientes?page=0&size=10`;
  const baseUrl = `${API_BASE_URL}/pacientes`;

  const pacientesDemo: PacienteDTO[] = [
    {
      id: 'pac-1',
      nombre: 'María',
      apellidos: 'García López',
      email: 'maria.garcia@example.com',
      telefono: '600111222',
      objetivo: 'Definición',
      fechaAlta: '2026-11-10'
    },
    {
      id: 'pac-2',
      nombre: 'Carlos',
      apellidos: 'Pérez Ruiz',
      email: 'carlos.perez@nutricion.es',
      telefono: '600333444',
      objetivo: 'Volumen',
      fechaAlta: '2026-11-12'
    },
    {
      id: 'pac-3',
      nombre: 'Lucía',
      apellidos: 'Martín',
      email: 'lucia.martin@example.com',
      fechaAlta: '2026-11-15'
    }
  ];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PacientesListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('filtra pacientes por nombre, apellidos sin tildes y email, y permite limpiar la búsqueda', () => {
    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    const listReq = httpMock.expectOne(listUrl);
    expect(listReq.request.method).toBe('GET');
    listReq.flush(pacientesDemo);
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector('#busquedaPacientes') as HTMLInputElement;
    expect(input).not.toBeNull();
    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(3);

    input.value = '  garcia  ';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    let filas = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filas.length).toBe(1);
    expect(filas[0].textContent).toContain('María García López');

    input.value = 'NUTRICION.ES';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    filas = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filas.length).toBe(1);
    expect(filas[0].textContent).toContain('Carlos Pérez Ruiz');

    const limpiarBtn = fixture.nativeElement.querySelector('.btn-limpiar') as HTMLButtonElement;
    expect(limpiarBtn).not.toBeNull();
    limpiarBtn.click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(3);
    expect(fixture.nativeElement.querySelector('.btn-limpiar')).toBeNull();
  });

  it('muestra mensaje de sin coincidencias cuando el filtro no encuentra resultados', () => {
    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(listUrl).flush(pacientesDemo);
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector('#busquedaPacientes') as HTMLInputElement;
    input.value = 'inexistente';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('table')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('No hay pacientes que coincidan con la búsqueda.');
    expect(fixture.nativeElement.textContent).not.toContain('No hay pacientes registrados.');
  });

  it('muestra mensaje de listado vacío cuando no hay pacientes registrados', () => {
    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(listUrl).flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('table')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('No hay pacientes registrados.');
  });

  it('elimina un paciente tras confirmación (soft-delete DELETE) y actualiza la vista filtrada', () => {
    spyOn(window, 'confirm').and.returnValue(true);

    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(listUrl).flush(pacientesDemo);
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector('#busquedaPacientes') as HTMLInputElement;
    input.value = 'example.com';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(2);

    const component = fixture.componentInstance;
    component.eliminar(pacientesDemo[0]);

    const delReq = httpMock.expectOne(`${baseUrl}/pac-1`);
    expect(delReq.request.method).toBe('DELETE');
    delReq.flush(null, { status: 204, statusText: 'No Content' });
    fixture.detectChanges();

    const filas = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filas.length).toBe(1);
    expect(filas[0].textContent).toContain('Lucía Martín');
    expect(component.eliminandoId).toBeNull();
    expect(component.errorEliminar).toBeNull();
  });

  it('no envía DELETE si se cancela la confirmación y muestra errorEliminar ante 404', () => {
    const confirmSpy = spyOn(window, 'confirm').and.returnValue(false);

    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(listUrl).flush(pacientesDemo);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.eliminar(pacientesDemo[0]);
    httpMock.expectNone(`${baseUrl}/pac-1`);

    confirmSpy.and.returnValue(true);
    component.eliminar(pacientesDemo[0]);

    httpMock
      .expectOne(`${baseUrl}/pac-1`)
      .flush('not found', { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    expect(component.errorEliminar).toBe('Paciente no encontrado.');
    expect(component.eliminandoId).toBeNull();
  });

  it('muestra error cuando falla la carga inicial y navega a nuevo, detalle y edición', () => {
    const navSpy = spyOn(router, 'navigate');
    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(listUrl).flush('error', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    const component = fixture.componentInstance;
    expect(component.error).toBe('No se pudieron cargar los pacientes.');
    expect(component.cargando).toBeFalse();

    component.irNuevo();
    component.verDetalle('pac-1');
    component.editar('pac-1');

    expect(navSpy).toHaveBeenCalledWith(['/pacientes/nuevo']);
    expect(navSpy).toHaveBeenCalledWith(['/pacientes', 'pac-1']);
    expect(navSpy).toHaveBeenCalledWith(['/pacientes', 'pac-1', 'editar']);
  });
});
