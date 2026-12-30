import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';

import { API_BASE_URL } from '../../core/api.config';
import { RevisionDTO } from '../../core/models/revision.dto';
import { RevisionesListComponent } from './revisiones-list.component';

describe('RevisionesListComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;
  const baseUrl = `${API_BASE_URL}/revisiones`;

  const revisionPendiente: RevisionDTO = {
    id: 'rev-1',
    pacienteId: 'pac-1',
    fechaRevision: '2026-12-18',
    deltaPeso: -1.5,
    deltaGrasa: -1.0,
    deltaMusculo: 0.4,
    ajustesDieta: '2100 kcal',
    ajustesEntreno: '4 días fuerza'
  };

  const revisionBlanco: RevisionDTO = {
    id: 'rev-2',
    pacienteId: 'pac-2',
    fechaRevision: '2026-12-19',
    deltaPeso: -0.5,
    deltaGrasa: -0.3,
    deltaMusculo: 0.1,
    pdfUrl: '   '
  };

  const revisionConPdf: RevisionDTO = {
    id: 'rev-3',
    pacienteId: 'pac-3',
    fechaRevision: '2026-12-20',
    deltaPeso: -2.0,
    deltaGrasa: -1.4,
    deltaMusculo: 0.5,
    pdfUrl: '/api/v1/revisiones/rev-3/pdf'
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RevisionesListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('muestra "Pendiente" cuando pdfUrl falta o está en blanco y "Disponible" cuando existe', () => {
    const fixture = TestBed.createComponent(RevisionesListComponent);
    fixture.detectChanges();

    const listReq = httpMock.expectOne(baseUrl);
    expect(listReq.request.method).toBe('GET');
    listReq.flush([revisionPendiente, revisionBlanco, revisionConPdf]);
    fixture.detectChanges();

    const headers = Array.from(fixture.nativeElement.querySelectorAll('thead th')).map((th) =>
      (th as HTMLElement).textContent?.trim()
    );
    expect(headers).toContain('PDF');

    const badges = Array.from(fixture.nativeElement.querySelectorAll('.pdf-badge')) as HTMLElement[];
    expect(badges.length).toBe(3);
    expect(badges[0].textContent?.trim()).toBe('Pendiente');
    expect(badges[0].classList.contains('pdf-pendiente')).toBeTrue();
    expect(badges[1].textContent?.trim()).toBe('Pendiente');
    expect(badges[1].classList.contains('pdf-pendiente')).toBeTrue();
    expect(badges[2].textContent?.trim()).toBe('Disponible');
    expect(badges[2].classList.contains('pdf-disponible')).toBeTrue();
  });

  it('descargarPdf descarga el PDF y refresca la revisión para actualizar el estado a "Disponible"', () => {
    spyOn(window.URL, 'createObjectURL').and.returnValue('blob:mock-list-pdf');
    const revokeSpy = spyOn(window.URL, 'revokeObjectURL');
    const clickSpy = spyOn(HTMLAnchorElement.prototype, 'click');

    const fixture = TestBed.createComponent(RevisionesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(baseUrl).flush([revisionPendiente, revisionConPdf]);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.descargarPdf('rev-1');

    const pdfReq = httpMock.expectOne(`${baseUrl}/rev-1/pdf`);
    expect(pdfReq.request.method).toBe('GET');
    expect(pdfReq.request.responseType).toBe('blob');
    pdfReq.flush(new Blob(['%PDF-1.4'], { type: 'application/pdf' }));

    expect(clickSpy).toHaveBeenCalledTimes(1);
    expect(revokeSpy).toHaveBeenCalledWith('blob:mock-list-pdf');
    expect(component.descargandoId).toBeNull();

    const refreshReq = httpMock.expectOne(`${baseUrl}/rev-1`);
    expect(refreshReq.request.method).toBe('GET');
    refreshReq.flush({ ...revisionPendiente, pdfUrl: '/api/v1/revisiones/rev-1/pdf' });
    fixture.detectChanges();

    const badges = Array.from(fixture.nativeElement.querySelectorAll('.pdf-badge')) as HTMLElement[];
    expect(badges.map((b) => b.textContent?.trim())).toEqual(['Disponible', 'Disponible']);
    expect(component.revisiones[0].pdfUrl).toBe('/api/v1/revisiones/rev-1/pdf');
    expect(component.error).toBe('');
    expect(component.errorPdf).toBe('');
  });

  it('mantiene la descarga y el listado visible si falla el refresco posterior', () => {
    spyOn(window.URL, 'createObjectURL').and.returnValue('blob:mock-list-pdf');
    spyOn(window.URL, 'revokeObjectURL');
    spyOn(HTMLAnchorElement.prototype, 'click');

    const fixture = TestBed.createComponent(RevisionesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(baseUrl).flush([revisionPendiente]);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.descargarPdf('rev-1');

    httpMock.expectOne(`${baseUrl}/rev-1/pdf`).flush(new Blob(['%PDF-1.4'], { type: 'application/pdf' }));
    httpMock.expectOne(`${baseUrl}/rev-1`).flush('error', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    expect(component.revisiones.length).toBe(1);
    expect(component.cargando).toBeFalse();
    expect(component.error).toBe('');
    expect(component.errorPdf).toBe('');
    expect(component.descargandoId).toBeNull();
  });

  it('muestra errorPdf y no refresca cuando falla la descarga del PDF con 404', () => {
    const fixture = TestBed.createComponent(RevisionesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(baseUrl).flush([revisionPendiente]);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.descargarPdf('rev-1');

    httpMock
      .expectOne(`${baseUrl}/rev-1/pdf`)
      .flush(new Blob(['not found']), { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    expect(component.errorPdf).toBe('Revisión no encontrada para generar PDF.');
    expect(component.descargandoId).toBeNull();
  });

  it('muestra error cuando falla el listado y navega a nueva revisión o detalle', () => {
    const navSpy = spyOn(router, 'navigate');
    const fixture = TestBed.createComponent(RevisionesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(baseUrl).flush('error', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    const component = fixture.componentInstance;
    expect(component.error).toBe('No se pudieron cargar las revisiones.');
    expect(component.cargando).toBeFalse();

    component.irNueva();
    component.verDetalle('rev-3');

    expect(navSpy).toHaveBeenCalledWith(['/revisiones/nueva']);
    expect(navSpy).toHaveBeenCalledWith(['/revisiones', 'rev-3']);
  });

  it('filtra revisiones por búsqueda sin tildes y por estado del PDF, y permite limpiar los filtros', () => {
    const fixture = TestBed.createComponent(RevisionesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(baseUrl).flush([revisionPendiente, revisionBlanco, revisionConPdf]);
    fixture.detectChanges();

    const busqueda = fixture.nativeElement.querySelector('#busquedaRevisiones') as HTMLInputElement;
    const selectPdf = fixture.nativeElement.querySelector('#filtroPdf') as HTMLSelectElement;
    expect(busqueda).not.toBeNull();
    expect(selectPdf).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.btn-limpiar')).toBeNull();

    busqueda.value = '  dias fuerza  ';
    busqueda.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    let filas = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filas.length).toBe(1);
    expect(filas[0].textContent).toContain('pac-1');

    busqueda.value = '';
    busqueda.dispatchEvent(new Event('input'));
    selectPdf.value = 'DISPONIBLE';
    selectPdf.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    filas = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filas.length).toBe(1);
    expect(filas[0].textContent).toContain('pac-3');

    selectPdf.value = 'PENDIENTE';
    selectPdf.dispatchEvent(new Event('change'));
    busqueda.value = 'PAC-2';
    busqueda.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    filas = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filas.length).toBe(1);
    expect(filas[0].textContent).toContain('pac-2');

    const limpiarBtn = fixture.nativeElement.querySelector('.btn-limpiar') as HTMLButtonElement;
    expect(limpiarBtn).not.toBeNull();
    limpiarBtn.click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(3);
    expect(fixture.nativeElement.querySelector('.btn-limpiar')).toBeNull();
  });

  it('diferencia lista vacía de búsqueda sin coincidencias cuando hay filtros activos', () => {
    const fixture = TestBed.createComponent(RevisionesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(baseUrl).flush([revisionPendiente, revisionConPdf]);
    fixture.detectChanges();

    const busqueda = fixture.nativeElement.querySelector('#busquedaRevisiones') as HTMLInputElement;
    busqueda.value = 'sin-coincidencia';
    busqueda.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('table')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('No hay revisiones que coincidan con los filtros.');
    expect(fixture.nativeElement.textContent).not.toContain('No hay revisiones registradas.');

    fixture.componentInstance.cargar();
    httpMock.expectOne(baseUrl).flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No hay revisiones registradas.');
  });

  it('actualiza dinámicamente las filas filtradas tras descargar y refrescar un PDF', () => {
    spyOn(window.URL, 'createObjectURL').and.returnValue('blob:mock-filter-pdf');
    spyOn(window.URL, 'revokeObjectURL');
    spyOn(HTMLAnchorElement.prototype, 'click');

    const fixture = TestBed.createComponent(RevisionesListComponent);
    fixture.detectChanges();

    httpMock.expectOne(baseUrl).flush([revisionPendiente, revisionBlanco, revisionConPdf]);
    fixture.detectChanges();

    const selectPdf = fixture.nativeElement.querySelector('#filtroPdf') as HTMLSelectElement;
    selectPdf.value = 'PENDIENTE';
    selectPdf.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(2);

    fixture.componentInstance.descargarPdf('rev-1');
    httpMock.expectOne(`${baseUrl}/rev-1/pdf`).flush(new Blob(['%PDF-1.4'], { type: 'application/pdf' }));
    httpMock.expectOne(`${baseUrl}/rev-1`).flush({
      ...revisionPendiente,
      pdfUrl: '/api/v1/revisiones/rev-1/pdf'
    });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(1);

    selectPdf.value = 'DISPONIBLE';
    selectPdf.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(2);
  });
});
