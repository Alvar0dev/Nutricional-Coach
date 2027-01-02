import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API_BASE_URL } from '../../core/api.config';
import { RecordatorioDTO } from '../../core/models/recordatorio.dto';
import { RecordatoriosListComponent } from './recordatorios-list.component';

describe('RecordatoriosListComponent', () => {
  let httpMock: HttpTestingController;
  const baseUrl = `${API_BASE_URL}/recordatorios`;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RecordatoriosListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('carga recordatorios PENDIENTE por defecto y cambia filtro a COMPLETADO y TODOS', () => {
    const fixture = TestBed.createComponent(RecordatoriosListComponent);
    fixture.detectChanges();

    const pendientes: RecordatorioDTO[] = [
      { id: 'rec-1', pacienteId: 'p-1', tipo: 'REVISION_MENSUAL', estado: 'PENDIENTE', feedbackPaciente: '' }
    ];
    const reqInit = httpMock.expectOne((r) => r.url === baseUrl && r.params.get('estado') === 'PENDIENTE');
    reqInit.flush(pendientes);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    expect(component.filtroEstado).toBe('PENDIENTE');
    expect(component.recordatorios.length).toBe(1);

    component.cambiarFiltro('COMPLETADO');
    const reqComp = httpMock.expectOne((r) => r.url === baseUrl && r.params.get('estado') === 'COMPLETADO');
    reqComp.flush([]);
    fixture.detectChanges();

    expect(component.recordatorios.length).toBe(0);
    expect(component.mensajeVacio).toBe('No hay recordatorios completados.');
    expect(fixture.nativeElement.textContent).toContain('No hay recordatorios completados.');

    const todos: RecordatorioDTO[] = [
      ...pendientes,
      { id: 'rec-2', pacienteId: 'p-1', tipo: 'REVISION_MENSUAL', estado: 'COMPLETADO', feedbackPaciente: 'Bien' }
    ];
    component.cambiarFiltro('TODOS');
    const reqTodos = httpMock.expectOne((r) => r.url === baseUrl && r.params.get('estado') === 'TODOS');
    reqTodos.flush(todos);
    fixture.detectChanges();

    expect(component.recordatorios.length).toBe(2);
    expect(fixture.nativeElement.textContent).toContain('COMPLETADO');
  });

  it('actualiza feedback con PATCH /recordatorios/{id}', () => {
    const fixture = TestBed.createComponent(RecordatoriosListComponent);
    fixture.detectChanges();

    const inicial: RecordatorioDTO[] = [
      { id: 'rec-1', pacienteId: 'p-1', tipo: 'REVISION_MENSUAL', estado: 'PENDIENTE', feedbackPaciente: '' }
    ];
    httpMock.expectOne((r) => r.url === baseUrl && r.params.get('estado') === 'PENDIENTE').flush(inicial);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.feedbackPorId['rec-1'] = 'Todo en orden';
    component.guardarFeedback(inicial[0]);

    const patchReq = httpMock.expectOne(`${baseUrl}/rec-1`);
    expect(patchReq.request.method).toBe('PATCH');
    patchReq.flush({ ...inicial[0], feedbackPaciente: 'Todo en orden' });

    expect(component.exitoFeedback).toBe('Feedback actualizado correctamente.');
    expect(component.recordatorios[0].feedbackPaciente).toBe('Todo en orden');
  });

  it('filtra sin tildes por pacienteId, fecha, tipo o feedback, limpia y mantiene búsqueda entre tabs', () => {
    const fixture = TestBed.createComponent(RecordatoriosListComponent);
    fixture.detectChanges();

    const pendientes: RecordatorioDTO[] = [
      { id: 'rec-1', pacienteId: 'pac-alfa', fechaProgramada: '2026-12-01', tipo: 'REVISION_MENSUAL', estado: 'PENDIENTE', feedbackPaciente: 'Revisión inicial' },
      { id: 'rec-2', pacienteId: 'pac-beta', fechaProgramada: '2026-12-10', tipo: 'SEGUIMIENTO', estado: 'PENDIENTE', feedbackPaciente: '' }
    ];
    httpMock.expectOne((r) => r.url === baseUrl && r.params.get('estado') === 'PENDIENTE').flush(pendientes);
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector('#busquedaRecordatorios') as HTMLInputElement;
    expect(input).not.toBeNull();
    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(2);

    input.value = '  revision  ';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    let filas = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filas.length).toBe(1);
    expect(filas[0].textContent).toContain('pac-alfa');

    const todos: RecordatorioDTO[] = [
      ...pendientes,
      { id: 'rec-3', pacienteId: 'pac-alfa', fechaProgramada: '2026-11-01', tipo: 'REVISION_MENSUAL', estado: 'COMPLETADO', feedbackPaciente: 'Sin molestias' }
    ];
    input.value = 'PAC-ALFA';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    fixture.componentInstance.cambiarFiltro('TODOS');
    httpMock.expectOne((r) => r.url === baseUrl && r.params.get('estado') === 'TODOS').flush(todos);
    fixture.detectChanges();

    filas = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLElement[];
    expect(filas.length).toBe(2);
    expect(fixture.nativeElement.textContent).not.toContain('pac-beta');

    const limpiarBtn = fixture.nativeElement.querySelector('.btn-limpiar') as HTMLButtonElement;
    expect(limpiarBtn).not.toBeNull();
    limpiarBtn.click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(3);
    expect(fixture.nativeElement.querySelector('.btn-limpiar')).toBeNull();
  });

  it('muestra mensaje específico si ningún recordatorio coincide con la búsqueda', () => {
    const fixture = TestBed.createComponent(RecordatoriosListComponent);
    fixture.detectChanges();

    httpMock.expectOne((r) => r.url === baseUrl && r.params.get('estado') === 'PENDIENTE').flush([
      { id: 'rec-1', pacienteId: 'pac-1', tipo: 'REVISION_MENSUAL', estado: 'PENDIENTE', feedbackPaciente: '' }
    ]);
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector('#busquedaRecordatorios') as HTMLInputElement;
    input.value = 'inexistente';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('table')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('No hay recordatorios que coincidan con la búsqueda.');
    expect(fixture.nativeElement.textContent).not.toContain('No hay recordatorios pendientes.');
  });

  it('limpia filas previas y oculta la tabla si falla el cambio de tab de estado', () => {
    const fixture = TestBed.createComponent(RecordatoriosListComponent);
    fixture.detectChanges();

    httpMock.expectOne((r) => r.url === baseUrl && r.params.get('estado') === 'PENDIENTE').flush([
      { id: 'rec-1', pacienteId: 'pac-1', tipo: 'REVISION_MENSUAL', estado: 'PENDIENTE', feedbackPaciente: '' }
    ]);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(1);

    fixture.componentInstance.cambiarFiltro('COMPLETADO');
    httpMock
      .expectOne((r) => r.url === baseUrl && r.params.get('estado') === 'COMPLETADO')
      .flush('error', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('table')).toBeNull();
    expect(fixture.nativeElement.querySelector('.error')?.textContent).toContain(
      'No se pudieron cargar los recordatorios.'
    );
  });

  it('maneja errores 404/500 al guardar feedback e ignora recordatorios sin id', () => {
    const fixture = TestBed.createComponent(RecordatoriosListComponent);
    fixture.detectChanges();

    const inicial: RecordatorioDTO[] = [
      { id: 'rec-1', pacienteId: 'p-1', tipo: 'REVISION_MENSUAL', estado: 'PENDIENTE', feedbackPaciente: '' }
    ];
    httpMock.expectOne((r) => r.url === baseUrl && r.params.get('estado') === 'PENDIENTE').flush(inicial);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    component.guardarFeedback({ pacienteId: 'p-sin-id', estado: 'PENDIENTE' });
    httpMock.expectNone(`${baseUrl}/undefined`);

    component.guardarFeedback(inicial[0]);
    httpMock.expectOne(`${baseUrl}/rec-1`).flush('not found', { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();
    expect(component.errorFeedback).toBe('Recordatorio no encontrado.');
    expect(component.guardandoId).toBeNull();

    component.guardarFeedback(inicial[0]);
    httpMock.expectOne(`${baseUrl}/rec-1`).flush('error', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();
    expect(component.errorFeedback).toBe('No se pudo actualizar el feedback.');
    expect(component.guardandoId).toBeNull();
  });
});
