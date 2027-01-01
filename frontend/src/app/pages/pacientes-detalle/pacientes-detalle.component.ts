import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';

import { MedicionBiometricaDTO } from '../../core/models/medicion.dto';
import { PacienteDTO } from '../../core/models/paciente.dto';
import { RevisionDTO } from '../../core/models/revision.dto';
import { MedicionService } from '../../core/services/medicion.service';
import { PacienteService } from '../../core/services/paciente.service';
import { RevisionService } from '../../core/services/revision.service';

/**
 * Página de detalle de paciente (S3, S4).
 * Consume GET /api/v1/pacientes/{id} (200/404) y permite dar de baja con DELETE /api/v1/pacientes/{id} (204/404).
 */
@Component({
  selector: 'app-pacientes-detalle',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './pacientes-detalle.component.html',
  styleUrl: './pacientes-detalle.component.css'
})
export class PacientesDetalleComponent implements OnInit {
  paciente?: PacienteDTO;
  mediciones: MedicionBiometricaDTO[] = [];
  revisiones: RevisionDTO[] = [];
  cargando = false;
  cargandoMediciones = false;
  cargandoRevisiones = false;
  error = '';
  errorMediciones = '';
  errorRevisiones = '';
  eliminando = false;
  errorEliminar = '';
  private cargaSeq = 0;

  constructor(
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly pacienteService: PacienteService,
    private readonly medicionService: MedicionService,
    private readonly revisionService: RevisionService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id')?.trim();
    if (!id) {
      this.error = 'ID de paciente no válido.';
      return;
    }
    this.cargar(id);
  }

  cargar(id: string): void {
    const seq = ++this.cargaSeq;
    this.cargando = true;
    this.error = '';
    this.paciente = undefined;
    this.mediciones = [];
    this.revisiones = [];
    this.cargandoMediciones = false;
    this.cargandoRevisiones = false;
    this.errorMediciones = '';
    this.errorRevisiones = '';

    this.pacienteService.obtenerPorId(id).subscribe({
      next: (paciente) => {
        if (seq !== this.cargaSeq) {
          return;
        }
        this.paciente = paciente;
        this.cargando = false;
        this.cargarResumen(paciente.id || id, seq);
      },
      error: () => {
        if (seq !== this.cargaSeq) {
          return;
        }
        this.error = 'No se encontró el paciente.';
        this.cargando = false;
      }
    });
  }

  get ultimaMedicion(): MedicionBiometricaDTO | undefined {
    return this.mediciones[0];
  }

  get medicionesRecientes(): MedicionBiometricaDTO[] {
    return this.mediciones.slice(0, 3);
  }

  get revisionesRecientes(): RevisionDTO[] {
    return this.revisiones.slice(0, 3);
  }

  formatearDelta(valor?: number): string {
    if (valor === undefined || valor === null) {
      return '-';
    }
    return valor > 0 ? `+${valor}` : `${valor}`;
  }

  verRevision(revisionId?: string): void {
    if (revisionId) {
      this.router.navigate(['/revisiones', revisionId]);
    }
  }

  private cargarResumen(pacienteId: string, seq: number): void {
    this.cargandoMediciones = true;
    this.errorMediciones = '';
    this.medicionService.listarPorPaciente(pacienteId).subscribe({
      next: (mediciones) => {
        if (seq !== this.cargaSeq) {
          return;
        }
        this.mediciones = this.ordenarPorFechaDesc(mediciones, (m) => m.fecha);
        this.cargandoMediciones = false;
      },
      error: () => {
        if (seq !== this.cargaSeq) {
          return;
        }
        this.errorMediciones = 'No se pudieron cargar las mediciones.';
        this.cargandoMediciones = false;
      }
    });

    this.cargandoRevisiones = true;
    this.errorRevisiones = '';
    this.revisionService.listar().subscribe({
      next: (revisiones) => {
        if (seq !== this.cargaSeq) {
          return;
        }
        const delPaciente = revisiones.filter((r) => r.pacienteId === pacienteId);
        this.revisiones = this.ordenarPorFechaDesc(delPaciente, (r) => r.fechaRevision);
        this.cargandoRevisiones = false;
      },
      error: () => {
        if (seq !== this.cargaSeq) {
          return;
        }
        this.errorRevisiones = 'No se pudieron cargar las revisiones.';
        this.cargandoRevisiones = false;
      }
    });
  }

  private ordenarPorFechaDesc<T>(items: T[], selectorFecha: (item: T) => string | undefined): T[] {
    return [...items].sort((a, b) => (selectorFecha(b) ?? '').localeCompare(selectorFecha(a) ?? ''));
  }

  irEditar(): void {
    if (this.paciente?.id) {
      this.router.navigate(['/pacientes', this.paciente.id, 'editar']);
    }
  }

  irMediciones(): void {
    if (this.paciente?.id) {
      this.router.navigate(['/pacientes', this.paciente.id, 'mediciones']);
    }
  }

  irNuevaRevision(): void {
    if (this.paciente?.id) {
      this.router.navigate(['/pacientes', this.paciente.id, 'revisiones', 'nueva']);
    }
  }

  eliminar(): void {
    if (!this.paciente?.id) {
      return;
    }
    if (!confirm(`¿Estás seguro de dar de baja al paciente ${this.paciente.nombre} ${this.paciente.apellidos}?`)) {
      return;
    }
    this.eliminando = true;
    this.errorEliminar = '';
    this.pacienteService.eliminar(this.paciente.id).subscribe({
      next: () => {
        this.eliminando = false;
        this.router.navigate(['/pacientes']);
      },
      error: (err: HttpErrorResponse) => {
        this.errorEliminar =
          err.status === 404 ? 'Paciente no encontrado.' : 'No se pudo eliminar el paciente.';
        this.eliminando = false;
      }
    });
  }

  volver(): void {
    this.router.navigate(['/pacientes']);
  }
}
