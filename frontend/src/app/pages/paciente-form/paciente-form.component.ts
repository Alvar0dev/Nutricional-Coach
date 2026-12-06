import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { PacienteDTO } from '../../core/models/paciente.dto';

/**
 * Formulario presentacional compartido entre alta y edición de paciente.
 */
@Component({
  selector: 'app-paciente-form',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './paciente-form.component.html',
  styleUrl: './paciente-form.component.css'
})
export class PacienteFormComponent {
  @Input({ required: true }) paciente!: Omit<PacienteDTO, 'id' | 'fechaAlta'>;
  @Input() cargando = false;
  @Input() error = '';
  @Input() submitLabel = 'Guardar';
  @Input() cancelLabel = 'Cancelar';

  @Output() submitted = new EventEmitter<void>();
  @Output() cancelled = new EventEmitter<void>();
}
