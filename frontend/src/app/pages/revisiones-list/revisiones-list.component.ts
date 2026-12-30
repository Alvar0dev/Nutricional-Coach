import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';

import { RevisionDTO } from '../../core/models/revision.dto';
import { RevisionService } from '../../core/services/revision.service';
import { normalizarTextoBusqueda } from '../../core/utils/texto.utils';

export type FiltroPdfRevision = 'TODOS' | 'DISPONIBLE' | 'PENDIENTE';

/**
 * Página de listado de revisiones mensuales (S7, S9).
 * Consume GET /api/v1/revisiones y permite navegar al detalle o descargar el PDF de cada revisión.
 */
@Component({
  selector: 'app-revisiones-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './revisiones-list.component.html',
  styleUrl: './revisiones-list.component.css'
})
export class RevisionesListComponent implements OnInit {
  revisiones: RevisionDTO[] = [];
  terminoBusqueda = '';
  filtroPdf: FiltroPdfRevision = 'TODOS';
  cargando = false;
  error = '';
  descargandoId: string | null = null;
  errorPdf = '';

  constructor(
    private readonly revisionService: RevisionService,
    private readonly router: Router
  ) {}

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';
    this.revisionService.listar().subscribe({
      next: (revisiones) => {
        this.revisiones = revisiones;
        this.cargando = false;
      },
      error: () => {
        this.error = 'No se pudieron cargar las revisiones.';
        this.cargando = false;
      }
    });
  }

  irNueva(): void {
    this.router.navigate(['/revisiones/nueva']);
  }

  verDetalle(id: string): void {
    this.router.navigate(['/revisiones', id]);
  }

  get revisionesFiltradas(): RevisionDTO[] {
    const consulta = normalizarTextoBusqueda(this.terminoBusqueda);
    return this.revisiones.filter((rev) => {
      const pdfDisponible = this.tienePdf(rev);
      if (this.filtroPdf === 'DISPONIBLE' && !pdfDisponible) {
        return false;
      }
      if (this.filtroPdf === 'PENDIENTE' && pdfDisponible) {
        return false;
      }
      if (!consulta) {
        return true;
      }
      const texto = normalizarTextoBusqueda(
        `${rev.pacienteId} ${rev.fechaRevision ?? ''} ${rev.ajustesDieta ?? ''} ${rev.ajustesEntreno ?? ''} ${rev.comentariosAjuste ?? ''}`
      );
      return texto.includes(consulta);
    });
  }

  get hayFiltrosActivos(): boolean {
    return Boolean(this.terminoBusqueda.trim()) || this.filtroPdf !== 'TODOS';
  }

  limpiarFiltros(): void {
    this.terminoBusqueda = '';
    this.filtroPdf = 'TODOS';
  }

  tienePdf(revision: RevisionDTO): boolean {
    return Boolean(revision.pdfUrl?.trim());
  }

  estadoPdf(revision: RevisionDTO): string {
    return this.tienePdf(revision) ? 'Disponible' : 'Pendiente';
  }

  descargarPdf(id: string): void {
    this.descargandoId = id;
    this.errorPdf = '';
    this.revisionService.descargarPdf(id).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `revision-${id}.pdf`;
        a.click();
        window.URL.revokeObjectURL(url);
        this.descargandoId = null;
        this.refrescarRevisionTrasDescarga(id);
      },
      error: (err: HttpErrorResponse) => {
        this.errorPdf =
          err.status === 404 ? 'Revisión no encontrada para generar PDF.' : 'No se pudo descargar el PDF.';
        this.descargandoId = null;
      }
    });
  }

  private refrescarRevisionTrasDescarga(id: string): void {
    this.revisionService.obtenerPorId(id).subscribe({
      next: (actualizada) => {
        this.revisiones = this.revisiones.map((rev) => (rev.id === id ? actualizada : rev));
      },
      error: () => {
        // El PDF ya se descargó correctamente; un fallo de refresco no debe ocultar el listado ni el éxito.
      }
    });
  }
}
