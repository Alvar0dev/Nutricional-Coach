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
});
