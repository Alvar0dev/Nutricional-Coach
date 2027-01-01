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
  const listUrl = `${API_BASE_URL}/pacientes?page=1&size=10`;
  const crearPaginaLlena = (cantidad: number, inicio = 1): PacienteDTO[] =>
    Array.from({ length: cantidad }, (_, i) => ({
      id: `pac-${inicio + i}`,
      nombre: `Paciente ${inicio + i}`,
      apellidos: 'Prueba',
      email: `paciente${inicio + i}@example.com`,
      fechaAlta: '2026-11-10'
    }));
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

  it('navega entre páginas con Anterior/Siguiente y deshabilita los extremos correctamente', () => {
    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}?page=1&size=10`).flush(crearPaginaLlena(10, 1));
    fixture.detectChanges();

    const anterior = fixture.nativeElement.querySelector('.btn-pagina-anterior') as HTMLButtonElement;
    const siguiente = fixture.nativeElement.querySelector('.btn-pagina-siguiente') as HTMLButtonElement;
    expect(anterior.disabled).toBeTrue();
    expect(siguiente.disabled).toBeFalse();
    expect(fixture.nativeElement.querySelector('.pagina-actual')?.textContent).toContain('Página 1');

    siguiente.click();
    fixture.detectChanges();

    const reqPage2 = httpMock.expectOne(`${baseUrl}?page=2&size=10`);
    expect(reqPage2.request.method).toBe('GET');
    reqPage2.flush(crearPaginaLlena(2, 11));
    fixture.detectChanges();

    const anteriorP2 = fixture.nativeElement.querySelector('.btn-pagina-anterior') as HTMLButtonElement;
    const siguienteP2 = fixture.nativeElement.querySelector('.btn-pagina-siguiente') as HTMLButtonElement;
    expect(anteriorP2.disabled).toBeFalse();
    expect(siguienteP2.disabled).toBeTrue();
    expect(fixture.nativeElement.querySelector('.pagina-actual')?.textContent).toContain('Página 2');
    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(2);

    anteriorP2.click();
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}?page=1&size=10`).flush(crearPaginaLlena(10, 1));
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.pagina-actual')?.textContent).toContain('Página 1');
  });

  it('cambia el tamaño de página y reinicia a la página 1', () => {
    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}?page=1&size=10`).flush(crearPaginaLlena(10, 1));
    fixture.detectChanges();

    (fixture.nativeElement.querySelector('.btn-pagina-siguiente') as HTMLButtonElement).click();
    fixture.detectChanges();
    httpMock.expectOne(`${baseUrl}?page=2&size=10`).flush(crearPaginaLlena(10, 11));
    fixture.detectChanges();

    const select = fixture.nativeElement.querySelector('#tamanoPagina') as HTMLSelectElement;
    select.value = '5';
    select.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    const reqSize5 = httpMock.expectOne(`${baseUrl}?page=1&size=5`);
    expect(reqSize5.request.method).toBe('GET');
    reqSize5.flush(crearPaginaLlena(5, 1));
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.pagina-actual')?.textContent).toContain('Página 1');
    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(5);
  });

  it('muestra mensaje específico si una página > 1 llega vacía y permite volver a la página anterior', () => {
    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}?page=1&size=10`).flush(crearPaginaLlena(10, 1));
    fixture.detectChanges();

    (fixture.nativeElement.querySelector('.btn-pagina-siguiente') as HTMLButtonElement).click();
    fixture.detectChanges();
    httpMock.expectOne(`${baseUrl}?page=2&size=10`).flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No hay más pacientes en esta página.');
    expect(fixture.nativeElement.textContent).not.toContain('No hay pacientes registrados.');
    const anterior = fixture.nativeElement.querySelector('.btn-pagina-anterior') as HTMLButtonElement;
    expect(anterior).not.toBeNull();
    expect(anterior.disabled).toBeFalse();
  });

  it('retrocede a la página anterior y recarga tras eliminar el último paciente de una página > 1', () => {
    spyOn(window, 'confirm').and.returnValue(true);

    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}?page=1&size=10`).flush(crearPaginaLlena(10, 1));
    fixture.detectChanges();

    (fixture.nativeElement.querySelector('.btn-pagina-siguiente') as HTMLButtonElement).click();
    fixture.detectChanges();
    const filaUnicaPage2 = crearPaginaLlena(1, 11);
    httpMock.expectOne(`${baseUrl}?page=2&size=10`).flush(filaUnicaPage2);
    fixture.detectChanges();

    fixture.componentInstance.eliminar(filaUnicaPage2[0]);
    httpMock.expectOne(`${baseUrl}/pac-11`).flush(null, { status: 204, statusText: 'No Content' });

    const reqReloadPage1 = httpMock.expectOne(`${baseUrl}?page=1&size=10`);
    expect(reqReloadPage1.request.method).toBe('GET');
    reqReloadPage1.flush(crearPaginaLlena(10, 1));
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.pagina-actual')?.textContent).toContain('Página 1');
    expect((fixture.nativeElement.querySelector('.btn-pagina-anterior') as HTMLButtonElement).disabled).toBeTrue();
  });

  it('muestra seleccionado el tamaño de página inicial (10) en #tamanoPagina tras cargar', () => {
    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}?page=1&size=10`).flush(crearPaginaLlena(10, 1));
    fixture.detectChanges();

    const select = fixture.nativeElement.querySelector('#tamanoPagina') as HTMLSelectElement;
    expect(select).not.toBeNull();
    expect(select.value).toBe('10');
    expect(select.options[select.selectedIndex]?.value).toBe('10');
  });

  it('oculta filas obsoletas y mantiene accesible la paginación si falla la carga de página > 1', () => {
    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}?page=1&size=10`).flush(crearPaginaLlena(10, 1));
    fixture.detectChanges();

    (fixture.nativeElement.querySelector('.btn-pagina-siguiente') as HTMLButtonElement).click();
    fixture.detectChanges();
    httpMock.expectOne(`${baseUrl}?page=2&size=10`).flush('error', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.error')?.textContent).toContain('No se pudieron cargar los pacientes.');
    expect(fixture.nativeElement.querySelector('table')).toBeNull();
    const anterior = fixture.nativeElement.querySelector('.btn-pagina-anterior') as HTMLButtonElement;
    expect(anterior).not.toBeNull();
    expect(anterior.disabled).toBeFalse();
  });

  it('deshabilita Siguiente si pacientes.length < size e ignora tamaños inválidos', () => {
    const fixture = TestBed.createComponent(PacientesListComponent);
    fixture.detectChanges();

    expect(fixture.componentInstance.puedeIrAnterior).toBeFalse();
    expect(fixture.componentInstance.puedeIrSiguiente).toBeFalse();

    httpMock.expectOne(`${baseUrl}?page=1&size=10`).flush(crearPaginaLlena(9, 1));
    fixture.detectChanges();

    expect((fixture.nativeElement.querySelector('.btn-pagina-anterior') as HTMLButtonElement).disabled).toBeTrue();
    expect((fixture.nativeElement.querySelector('.btn-pagina-siguiente') as HTMLButtonElement).disabled).toBeTrue();

    fixture.componentInstance.cambiarTamano('0');
    fixture.componentInstance.cambiarTamano('-5');
    fixture.componentInstance.cambiarTamano('abc');
    httpMock.expectNone(`${baseUrl}?page=1&size=0`);
  });
});
