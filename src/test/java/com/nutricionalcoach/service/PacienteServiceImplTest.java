package com.nutricionalcoach.service;

import com.nutricionalcoach.dto.PacienteDTO;
import com.nutricionalcoach.model.Paciente;
import com.nutricionalcoach.repository.PacienteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PacienteServiceImplTest {

    @Mock
    private PacienteRepository pacienteRepository;

    @Mock
    private RecordatorioService recordatorioService;

    @InjectMocks
    private PacienteServiceImpl servicio;

    @Test
    void softDeletePacienteExistente_marcaActivoFalseYFechaBaja() {
        Paciente paciente = new Paciente("1", "Juan", "Pérez", "juan@test.com",
                "123456789", "perder peso", LocalDate.of(2024, 1, 1));
        when(pacienteRepository.findById("1")).thenReturn(Optional.of(paciente));

        boolean resultado = servicio.softDeletePaciente("1");

        assertThat(resultado).isTrue();
        assertThat(paciente.getActivo()).isFalse();
        assertThat(paciente.getFechaBaja()).isEqualTo(LocalDate.now());
        verify(pacienteRepository, times(1)).save(paciente);
    }

    @Test
    void softDeletePacienteInexistente_retornaFalse() {
        when(pacienteRepository.findById("no-existe")).thenReturn(Optional.empty());

        boolean resultado = servicio.softDeletePaciente("no-existe");

        assertThat(resultado).isFalse();
        verify(pacienteRepository, never()).save(any());
    }

    @Test
    void listarPacientesActivos_devuelveSoloActivosMapeadosADto() {
        Paciente activo = new Paciente("1", "Juan", "Pérez", "juan@test.com",
                "123456789", "perder peso", LocalDate.of(2024, 1, 1));
        Paciente inactivo = new Paciente("2", "Ana", "García", "ana@test.com",
                "987654321", "ganar masa", LocalDate.of(2024, 2, 1));
        inactivo.softDelete();

        when(pacienteRepository.findByActivoTrue()).thenReturn(List.of(activo));

        List<PacienteDTO> resultado = servicio.listarPacientesActivos(1, 20);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getId()).isEqualTo("1");
        assertThat(resultado.get(0).getNombre()).isEqualTo("Juan");
        verify(pacienteRepository, times(1)).findByActivoTrue();
    }

    @Test
    void actualizarPacienteExistenteActivo_actualizaCamposPreservandoIdFechaAltaYActivo() {
        LocalDate fechaAltaOriginal = LocalDate.of(2024, 1, 1);
        Paciente existente = new Paciente("1", "Juan", "Pérez", "juan@test.com",
                "123456789", "perder peso", fechaAltaOriginal);
        when(pacienteRepository.findById("1")).thenReturn(Optional.of(existente));
        when(pacienteRepository.save(any(Paciente.class))).thenAnswer(inv -> inv.getArgument(0));

        PacienteDTO entrada = new PacienteDTO("otro-id-ignorado", "Juan Carlos", "Pérez Gómez",
                "jc@test.com", "600111222", "ganar masa", LocalDate.of(2099, 12, 31));

        Optional<PacienteDTO> resultado = servicio.actualizarPaciente("1", entrada);

        assertThat(resultado).isPresent();
        PacienteDTO dto = resultado.get();
        assertThat(dto.getId()).isEqualTo("1");
        assertThat(dto.getFechaAlta()).isEqualTo(fechaAltaOriginal);
        assertThat(dto.getNombre()).isEqualTo("Juan Carlos");
        assertThat(dto.getApellidos()).isEqualTo("Pérez Gómez");
        assertThat(dto.getEmail()).isEqualTo("jc@test.com");
        assertThat(dto.getTelefono()).isEqualTo("600111222");
        assertThat(dto.getObjetivo()).isEqualTo("ganar masa");
        assertThat(existente.getActivo()).isTrue();
        assertThat(existente.getFechaBaja()).isNull();
        verify(pacienteRepository, times(1)).save(existente);
    }

    @Test
    void actualizarPacienteInexistente_retornaVacioYSinGuardar() {
        when(pacienteRepository.findById("no-existe")).thenReturn(Optional.empty());
        PacienteDTO entrada = new PacienteDTO(null, "Juan", "Pérez", "juan@test.com", null, null, null);

        Optional<PacienteDTO> resultado = servicio.actualizarPaciente("no-existe", entrada);

        assertThat(resultado).isEmpty();
        verify(pacienteRepository, never()).save(any());
    }

    @Test
    void actualizarPacienteDadoDeBaja_retornaVacioYNoReactivaPaciente() {
        Paciente inactivo = new Paciente("1", "Juan", "Pérez", "juan@test.com",
                "123456789", "perder peso", LocalDate.of(2024, 1, 1));
        inactivo.softDelete();
        when(pacienteRepository.findById("1")).thenReturn(Optional.of(inactivo));

        PacienteDTO entrada = new PacienteDTO(null, "Juan", "Pérez", "nuevo@test.com", null, null, null);

        Optional<PacienteDTO> resultado = servicio.actualizarPaciente("1", entrada);

        assertThat(resultado).isEmpty();
        assertThat(inactivo.getActivo()).isFalse();
        verify(pacienteRepository, never()).save(any());
    }

    @Test
    void actualizarPacienteSinNombreOEmail_lanzaExcepcion() {
        PacienteDTO sinNombre = new PacienteDTO(null, "  ", "Pérez", "juan@test.com", null, null, null);
        PacienteDTO sinEmail = new PacienteDTO(null, "Juan", "Pérez", null, null, null, null);

        assertThatThrownBy(() -> servicio.actualizarPaciente("1", sinNombre))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> servicio.actualizarPaciente("1", sinEmail))
                .isInstanceOf(IllegalArgumentException.class);
        verify(pacienteRepository, never()).findById(any());
        verify(pacienteRepository, never()).save(any());
    }

    @Test
    void crearPacienteValido_programaPrimerSeguimientoMensual() {
        LocalDate alta = LocalDate.of(2026, 12, 1);
        when(pacienteRepository.save(any(Paciente.class))).thenAnswer(inv -> {
            Paciente p = inv.getArgument(0);
            p.setId("pac-nuevo");
            return p;
        });

        PacienteDTO entrada = new PacienteDTO(null, "Lucía", "Gómez", "lucia@test.com", "611000111", "Fuerza", alta);

        PacienteDTO creado = servicio.crearPaciente(entrada);

        assertThat(creado.getId()).isEqualTo("pac-nuevo");
        verify(recordatorioService, times(1)).programarSeguimientoMensual("pac-nuevo", alta);
    }
}
