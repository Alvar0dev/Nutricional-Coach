import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';

import { FiltroEstadoRecordatorio, RecordatorioDTO } from '../../core/models/recordatorio.dto';
import { RecordatorioService } from '../../core/services/recordatorio.service';
import { normalizarTextoBusqueda } from '../../core/utils/texto.utils';

/**
 * Página de listado de recordatorios (pendientes, completados o todos) y actualización de feedback (S10, S11).
 * Consume GET /api/v1/recordatorios?estado=... y PATCH /api/v1/recordatorios/{id}.
 */
@Component({
  selector: 'app-recordatorios-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './recordatorios-list.component.html',
  styleUrl: './recordatorios-list.component.css'
})
export class RecordatoriosListComponent implements OnInit {
  readonly opcionesFiltro: ReadonlyArray<{ valor: FiltroEstadoRecordatorio; etiqueta: string }> = [
    { valor: 'PENDIENTE', etiqueta: 'Pendientes' },
    { valor: 'COMPLETADO', etiqueta: 'Completados' },
    { valor: 'TODOS', etiqueta: 'Todos' }
  ];
  private readonly mensajesVacios: Record<FiltroEstadoRecordatorio, string> = {
    PENDIENTE: 'No hay recordatorios pendientes.',
    COMPLETADO: 'No hay recordatorios completados.',
    TODOS: 'No hay recordatorios registrados.'
  };

  filtroEstado: FiltroEstadoRecordatorio = 'PENDIENTE';
  terminoBusqueda = '';
  recordatorios: RecordatorioDTO[] = [];
  feedbackPorId: Record<string, string> = {};
  cargando = false;
  error = '';
  guardandoId: string | null = null;
  errorFeedback = '';
  exitoFeedback = '';
  private cargaSeq = 0;

  constructor(private readonly recordatorioService: RecordatorioService) {}

  ngOnInit(): void {
    this.cargar();
  }

  get mensajeVacio(): string {
    return this.mensajesVacios[this.filtroEstado];
  }

  get recordatoriosFiltrados(): RecordatorioDTO[] {
    const consulta = normalizarTextoBusqueda(this.terminoBusqueda);
    if (!consulta) {
      return this.recordatorios;
    }
    return this.recordatorios.filter((rec) => {
      const texto = normalizarTextoBusqueda(
        `${rec.pacienteId} ${rec.fechaProgramada ?? ''} ${rec.tipo ?? ''} ${rec.estado ?? ''} ${rec.feedbackPaciente ?? ''}`
      );
      return texto.includes(consulta);
    });
  }

  get hayBusquedaActiva(): boolean {
    return Boolean(this.terminoBusqueda.trim());
  }

  limpiarBusqueda(): void {
    this.terminoBusqueda = '';
  }

  cambiarFiltro(estado: FiltroEstadoRecordatorio): void {
    this.filtroEstado = estado;
    this.errorFeedback = '';
    this.exitoFeedback = '';
    this.cargar();
  }

  cargar(): void {
    const seq = ++this.cargaSeq;
    this.cargando = true;
    this.error = '';
    this.recordatorioService.listar(this.filtroEstado).subscribe({
      next: (recordatorios) => {
        if (seq !== this.cargaSeq) {
          return;
        }
        this.recordatorios = recordatorios;
        this.feedbackPorId = {};
        for (const r of recordatorios) {
          if (r.id) {
            this.feedbackPorId[r.id] = r.feedbackPaciente ?? '';
          }
        }
        this.cargando = false;
      },
      error: () => {
        if (seq !== this.cargaSeq) {
          return;
        }
        this.recordatorios = [];
        this.feedbackPorId = {};
        this.error = 'No se pudieron cargar los recordatorios.';
        this.cargando = false;
      }
    });
  }

  guardarFeedback(recordatorio: RecordatorioDTO): void {
    if (!recordatorio.id) {
      return;
    }
    const id = recordatorio.id;
    const texto = this.feedbackPorId[id] ?? '';
    this.guardandoId = id;
    this.errorFeedback = '';
    this.exitoFeedback = '';

    this.recordatorioService.actualizarFeedback(id, texto).subscribe({
      next: (actualizado) => {
        this.recordatorios = this.recordatorios.map((r) =>
          r.id === id ? actualizado : r
        );
        this.feedbackPorId[id] = actualizado.feedbackPaciente ?? texto;
        this.guardandoId = null;
        this.exitoFeedback = 'Feedback actualizado correctamente.';
      },
      error: (err: HttpErrorResponse) => {
        this.errorFeedback =
          err.status === 404
            ? 'Recordatorio no encontrado.'
            : 'No se pudo actualizar el feedback.';
        this.guardandoId = null;
      }
    });
  }
}
