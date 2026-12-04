import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';

import { PacienteDTO } from '../../core/models/paciente.dto';
import { PacienteService } from '../../core/services/paciente.service';
import { PacienteFormComponent } from '../paciente-form/paciente-form.component';

/**
 * Página de edición de paciente (updatePatient — PUT /api/v1/pacientes/{id}).
 */
@Component({
  selector: 'app-pacientes-editar',
  standalone: true,
  imports: [CommonModule, PacienteFormComponent],
  templateUrl: './pacientes-editar.component.html',
  styleUrl: './pacientes-editar.component.css'
})
export class PacientesEditarComponent implements OnInit {
  pacienteId = '';
  paciente: Omit<PacienteDTO, 'id' | 'fechaAlta'> = {
    nombre: '',
    apellidos: '',
    email: '',
    telefono: '',
    objetivo: ''
  };
  cargando = false;
  guardando = false;
  cargado = false;
  error = '';

  constructor(
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly pacienteService: PacienteService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.error = 'ID de paciente no válido.';
      return;
    }
    this.pacienteId = id;
    this.cargar(id);
  }

  cargar(id: string): void {
    this.cargando = true;
    this.error = '';
    this.pacienteService.obtenerPorId(id).subscribe({
      next: (data) => {
        this.paciente = {
          nombre: data.nombre,
          apellidos: data.apellidos ?? '',
          email: data.email,
          telefono: data.telefono ?? '',
          objetivo: data.objetivo ?? ''
        };
        this.cargado = true;
        this.cargando = false;
      },
      error: () => {
        this.error = 'No se encontró el paciente.';
        this.cargando = false;
      }
    });
  }

  guardar(): void {
    if (!this.pacienteId) {
      return;
    }
    this.guardando = true;
    this.error = '';
    this.pacienteService.actualizar(this.pacienteId, this.paciente).subscribe({
      next: () => {
        this.guardando = false;
        this.router.navigate(['/pacientes', this.pacienteId]);
      },
      error: (err: HttpErrorResponse) => {
        if (err.status === 404) {
          this.error = 'Paciente no encontrado.';
        } else if (err.status === 400) {
          this.error = 'Verifica nombre y email obligatorios.';
        } else {
          this.error = 'No se pudo actualizar el paciente.';
        }
        this.guardando = false;
      }
    });
  }

  cancelar(): void {
    if (this.pacienteId && this.cargado) {
      this.router.navigate(['/pacientes', this.pacienteId]);
      return;
    }
    this.router.navigate(['/pacientes']);
  }
}
