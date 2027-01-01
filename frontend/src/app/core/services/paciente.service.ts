import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_BASE_URL } from '../api.config';
import { PacienteDTO } from '../models/paciente.dto';

/**
 * Servicio de pacientes que consume la API del backend Nutricional Coach.
 * Endpoints: POST /pacientes, GET /pacientes, GET /pacientes/{id}, PUT /pacientes/{id}, DELETE /pacientes/{id} (soft-delete).
 */
@Injectable({ providedIn: 'root' })
export class PacienteService {
  private readonly base = `${API_BASE_URL}/pacientes`;

  constructor(private readonly http: HttpClient) {}

  /** Lista solo pacientes activos con paginación 1-based page/size (GET /pacientes). */
  listar(page = 1, size = 10): Observable<PacienteDTO[]> {
    return this.http.get<PacienteDTO[]>(`${this.base}?page=${page}&size=${size}`);
  }

  /** Obtiene un paciente por ID (GET /pacientes/{id}). */
  obtenerPorId(id: string): Observable<PacienteDTO> {
    return this.http.get<PacienteDTO>(`${this.base}/${id}`);
  }

  /** Da de alta un paciente (POST /pacientes). Devuelve 201 Created + Location. */
  crear(paciente: Omit<PacienteDTO, 'id' | 'fechaAlta'>): Observable<PacienteDTO> {
    return this.http.post<PacienteDTO>(this.base, paciente);
  }

  /** Actualiza un paciente activo existente (PUT /pacientes/{id}). Devuelve 200 OK o 400/404. */
  actualizar(id: string, paciente: Omit<PacienteDTO, 'id' | 'fechaAlta'>): Observable<PacienteDTO> {
    return this.http.put<PacienteDTO>(`${this.base}/${id}`, paciente);
  }

  /** Da de baja un paciente mediante soft-delete (DELETE /pacientes/{id}). Responde 204 No Content o 404 Not Found. */
  eliminar(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }
}