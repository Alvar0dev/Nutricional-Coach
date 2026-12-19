import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';

import { API_BASE_URL } from '../../core/api.config';
import { RevisionDTO } from '../../core/models/revision.dto';
import { RevisionesDetalleComponent } from './revisiones-detalle.component';

describe('RevisionesDetalleComponent', () => {
  let httpMock: HttpTestingController;
  const baseUrl = `${API_BASE_URL}/revisiones`;

  const revisionBase: RevisionDTO = {
    id: 'rev-1',
    pacienteId: 'pac-1',
    fechaRevision: '2026-12-18',
    deltaPeso: -1.5,
    deltaGrasa: -1.0,
    deltaMusculo: 0.4,
    ajustesDieta: '2100 kcal',
    ajustesEntreno: '4 días fuerza',
    comentariosAjuste: 'Buen progreso'
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RevisionesDetalleComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: 'rev-1' }) } }
        }
      ]
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('muestra "Pendiente de generar" cuando pdfUrl falta o está en blanco y muestra la URL cuando existe', () => {
    const fixture = TestBed.createComponent(RevisionesDetalleComponent);
    fixture.detectChanges();

    const initReq = httpMock.expectOne(`${baseUrl}/rev-1`);
    expect(initReq.request.method).toBe('GET');
    initReq.flush({ ...revisionBase, pdfUrl: undefined });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('URL del PDF');
    expect(fixture.nativeElement.textContent).toContain('Pendiente de generar');

    fixture.componentInstance.cargar('rev-1');
    httpMock.expectOne(`${baseUrl}/rev-1`).flush({ ...revisionBase, pdfUrl: '   ' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Pendiente de generar');

    fixture.componentInstance.cargar('rev-1');
    httpMock.expectOne(`${baseUrl}/rev-1`).flush({
      ...revisionBase,
      pdfUrl: '/api/v1/revisiones/rev-1/pdf'
    });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('/api/v1/revisiones/rev-1/pdf');
    expect(fixture.nativeElement.textContent).not.toContain('Pendiente de generar');
  });

  it('descargarPdf descarga el PDF y refresca la revisión para mostrar el pdfUrl persistido', () => {
    spyOn(window.URL, 'createObjectURL').and.returnValue('blob:mock-pdf');
    const revokeSpy = spyOn(window.URL, 'revokeObjectURL');
    const clickSpy = spyOn(HTMLAnchorElement.prototype, 'click');

    const fixture = TestBed.createComponent(RevisionesDetalleComponent);
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}/rev-1`).flush({ ...revisionBase, pdfUrl: undefined });
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.descargarPdf();

    const pdfReq = httpMock.expectOne(`${baseUrl}/rev-1/pdf`);
    expect(pdfReq.request.method).toBe('GET');
    expect(pdfReq.request.responseType).toBe('blob');
    pdfReq.flush(new Blob(['%PDF-1.4'], { type: 'application/pdf' }));

    expect(clickSpy).toHaveBeenCalledTimes(1);
    expect(revokeSpy).toHaveBeenCalledWith('blob:mock-pdf');
    expect(component.descargandoPdf).toBeFalse();

    const refreshReq = httpMock.expectOne(`${baseUrl}/rev-1`);
    expect(refreshReq.request.method).toBe('GET');
    refreshReq.flush({ ...revisionBase, pdfUrl: '/api/v1/revisiones/rev-1/pdf' });
    fixture.detectChanges();

    expect(component.revision?.pdfUrl).toBe('/api/v1/revisiones/rev-1/pdf');
    expect(component.error).toBe('');
    expect(component.errorPdf).toBe('');
    expect(fixture.nativeElement.textContent).toContain('/api/v1/revisiones/rev-1/pdf');
  });

  it('mantiene la descarga y la revisión visible si el refresco posterior falla', () => {
    spyOn(window.URL, 'createObjectURL').and.returnValue('blob:mock-pdf');
    spyOn(window.URL, 'revokeObjectURL');
    spyOn(HTMLAnchorElement.prototype, 'click');

    const fixture = TestBed.createComponent(RevisionesDetalleComponent);
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}/rev-1`).flush({ ...revisionBase, pdfUrl: undefined });
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.descargarPdf();

    httpMock.expectOne(`${baseUrl}/rev-1/pdf`).flush(new Blob(['%PDF-1.4'], { type: 'application/pdf' }));

    const refreshReq = httpMock.expectOne(`${baseUrl}/rev-1`);
    refreshReq.flush('error', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    expect(component.revision?.id).toBe('rev-1');
    expect(component.error).toBe('');
    expect(component.errorPdf).toBe('');
    expect(component.descargandoPdf).toBeFalse();
  });

  it('muestra errorPdf y no refresca cuando falla la descarga del PDF con 404', () => {
    const fixture = TestBed.createComponent(RevisionesDetalleComponent);
    fixture.detectChanges();

    httpMock.expectOne(`${baseUrl}/rev-1`).flush({ ...revisionBase, pdfUrl: undefined });
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.descargarPdf();

    const pdfReq = httpMock.expectOne(`${baseUrl}/rev-1/pdf`);
    pdfReq.flush(new Blob(['not found']), { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    expect(component.errorPdf).toBe('No se encontró el PDF de la revisión.');
    expect(component.descargandoPdf).toBeFalse();
  });
});
