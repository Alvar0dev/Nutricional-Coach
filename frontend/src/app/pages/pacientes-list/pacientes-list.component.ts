import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';

import { PacienteDTO } from '../../core/models/paciente.dto';
import { PacienteService } from '../../core/services/paciente.service';
import { normalizarTextoBusqueda } from '../../core/utils/texto.utils';

/**
 * Página de listado de pacientes (S2, S4).
 * Consume GET /api/v1/pacientes (muestra solo activos) y DELETE /api/v1/pacientes/{id} (soft-delete).
 */
@Component({
  selector: 'app-pacientes-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './pacientes-list.component.html',
  styleUrl: './pacientes-list.component.css'
})
export class PacientesListComponent implements OnInit {
  pacientes: PacienteDTO[] = [];
  terminoBusqueda = '';
  page = 1;
  size = 10;
  readonly tamanosPagina = [5, 10, 20];
  cargando = false;
  error = '';
  eliminandoId: string | null = null;
  errorEliminar: string | null = null;

  constructor(
    private readonly pacienteService: PacienteService,
    private readonly router: Router
  ) {}

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';
    this.pacienteService.listar(this.page, this.size).subscribe({
      next: (pacientes) => {
        this.pacientes = pacientes;
        this.cargando = false;
      },
      error: () => {
        this.pacientes = [];
        this.error = 'No se pudieron cargar los pacientes.';
        this.cargando = false;
      }
    });
  }

  get puedeIrAnterior(): boolean {
    return !this.cargando && this.page > 1;
  }

  get puedeIrSiguiente(): boolean {
    return !this.cargando && this.pacientes.length === this.size;
  }

  paginaAnterior(): void {
    if (!this.puedeIrAnterior) {
      return;
    }
    this.cargarPagina(this.page - 1);
  }

  paginaSiguiente(): void {
    if (!this.puedeIrSiguiente) {
      return;
    }
    this.cargarPagina(this.page + 1);
  }

  cambiarTamano(nuevoTamano: number | string): void {
    const parsed = Number(nuevoTamano);
    if (!Number.isInteger(parsed) || parsed < 1) {
      return;
    }
    this.size = parsed;
    this.cargarPagina(1);
  }

  private cargarPagina(pagina: number): void {
    this.page = pagina;
    this.errorEliminar = null;
    this.cargar();
  }

  get pacientesFiltrados(): PacienteDTO[] {
    const consulta = normalizarTextoBusqueda(this.terminoBusqueda);
    if (!consulta) {
      return this.pacientes;
    }
    return this.pacientes.filter((paciente) => {
      const nombreCompleto = normalizarTextoBusqueda(`${paciente.nombre ?? ''} ${paciente.apellidos ?? ''}`);
      const email = normalizarTextoBusqueda(paciente.email);
      return nombreCompleto.includes(consulta) || email.includes(consulta);
    });
  }

  limpiarBusqueda(): void {
    this.terminoBusqueda = '';
  }

  irNuevo(): void {
    this.router.navigate(['/pacientes/nuevo']);
  }

  verDetalle(id: string): void {
    this.router.navigate(['/pacientes', id]);
  }

  editar(id: string): void {
    this.router.navigate(['/pacientes', id, 'editar']);
  }

  eliminar(paciente: PacienteDTO): void {
    if (!paciente.id) {
      return;
    }
    if (!confirm(`¿Estás seguro de dar de baja al paciente ${paciente.nombre} ${paciente.apellidos}?`)) {
      return;
    }
    this.eliminandoId = paciente.id;
    this.errorEliminar = null;
    this.pacienteService.eliminar(paciente.id).subscribe({
      next: () => {
        this.pacientes = this.pacientes.filter((p) => p.id !== paciente.id);
        this.eliminandoId = null;
        if (this.pacientes.length === 0 && this.page > 1) {
          this.cargarPagina(this.page - 1);
        }
      },
      error: (err: HttpErrorResponse) => {
        this.errorEliminar =
          err.status === 404 ? 'Paciente no encontrado.' : 'No se pudo eliminar el paciente.';
        this.eliminandoId = null;
      }
    });
  }
}