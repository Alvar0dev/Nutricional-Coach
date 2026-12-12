package com.nutricionalcoach.service;

import com.nutricionalcoach.dto.RecordatorioDTO;
import com.nutricionalcoach.model.Recordatorio;
import com.nutricionalcoach.repository.RecordatorioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecordatorioServiceImplTest {

    @Mock
    private RecordatorioRepository recordatorioRepository;

    @InjectMocks
    private RecordatorioServiceImpl servicio;

    @Test
    void programarSeguimientoMensual_creaRecordatorioPendienteUnMesDespues() {
        LocalDate fechaBase = LocalDate.of(2026, 11, 15);
        when(recordatorioRepository.findByPacienteIdAndTipoAndEstado("pac-1", "REVISION_MENSUAL", "PENDIENTE"))
                .thenReturn(List.of());
        when(recordatorioRepository.save(any(Recordatorio.class))).thenAnswer(inv -> inv.getArgument(0));

        RecordatorioDTO creado = servicio.programarSeguimientoMensual("pac-1", fechaBase);

        assertThat(creado.getPacienteId()).isEqualTo("pac-1");
        assertThat(creado.getTipo()).isEqualTo("REVISION_MENSUAL");
        assertThat(creado.getEstado()).isEqualTo("PENDIENTE");
        assertThat(creado.getFechaProgramada()).isEqualTo(LocalDate.of(2026, 12, 15));
        verify(recordatorioRepository, times(1)).save(any(Recordatorio.class));
    }

    @Test
    void programarSeguimientoMensual_completaPreviosYNoDuplicaMismaFecha() {
        LocalDate fechaBase = LocalDate.of(2026, 11, 15);
        LocalDate fechaObjetivo = LocalDate.of(2026, 12, 15);

        Recordatorio previoAntiguo = new Recordatorio("rec-old", "pac-1",
                LocalDate.of(2026, 11, 15), "REVISION_MENSUAL", "PENDIENTE", null);
        Recordatorio yaExistente = new Recordatorio("rec-same", "pac-1",
                fechaObjetivo, "REVISION_MENSUAL", "PENDIENTE", null);

        when(recordatorioRepository.findByPacienteIdAndTipoAndEstado("pac-1", "REVISION_MENSUAL", "PENDIENTE"))
                .thenReturn(List.of(previoAntiguo, yaExistente));
        when(recordatorioRepository.save(any(Recordatorio.class))).thenAnswer(inv -> inv.getArgument(0));

        RecordatorioDTO resultado = servicio.programarSeguimientoMensual("pac-1", fechaBase);

        assertThat(previoAntiguo.getEstado()).isEqualTo("COMPLETADO");
        assertThat(resultado.getId()).isEqualTo("rec-same");
        assertThat(resultado.getEstado()).isEqualTo("PENDIENTE");

        ArgumentCaptor<Recordatorio> savedCaptor = ArgumentCaptor.forClass(Recordatorio.class);
        verify(recordatorioRepository, times(1)).save(savedCaptor.capture());
        assertThat(savedCaptor.getValue().getId()).isEqualTo("rec-old");
    }

    @Test
    void programarSeguimientoMensual_revisionRetroactiva_noCierraRecordatorioFuturoNiDuplica() {
        LocalDate fechaRetroactiva = LocalDate.of(2026, 11, 20);
        Recordatorio antiguo = new Recordatorio("rec-old", "pac-1",
                LocalDate.of(2026, 11, 10), "REVISION_MENSUAL", "PENDIENTE", null);
        Recordatorio futuro = new Recordatorio("rec-future", "pac-1",
                LocalDate.of(2027, 2, 15), "REVISION_MENSUAL", "PENDIENTE", null);

        when(recordatorioRepository.findByPacienteIdAndTipoAndEstado("pac-1", "REVISION_MENSUAL", "PENDIENTE"))
                .thenReturn(List.of(antiguo, futuro));
        when(recordatorioRepository.save(any(Recordatorio.class))).thenAnswer(inv -> inv.getArgument(0));

        RecordatorioDTO resultado = servicio.programarSeguimientoMensual("pac-1", fechaRetroactiva);

        assertThat(futuro.getEstado()).isEqualTo("PENDIENTE");
        assertThat(antiguo.getEstado()).isEqualTo("COMPLETADO");
        assertThat(resultado.getId()).isEqualTo("rec-future");
        assertThat(resultado.getFechaProgramada()).isEqualTo(LocalDate.of(2027, 2, 15));

        ArgumentCaptor<Recordatorio> savedCaptor = ArgumentCaptor.forClass(Recordatorio.class);
        verify(recordatorioRepository, times(1)).save(savedCaptor.capture());
        assertThat(savedCaptor.getValue().getId()).isEqualTo("rec-old");
    }

    @Test
    void programarSeguimientoMensual_pacienteInvalido_lanzaExcepcion() {
        assertThatThrownBy(() -> servicio.programarSeguimientoMensual(" ", LocalDate.now()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(recordatorioRepository, never()).save(any());
    }

    @Test
    void listarRecordatorios_filtraPorPendienteCompletadoYTodos() {
        Recordatorio pendiente = new Recordatorio("rec-p", "pac-1",
                LocalDate.of(2026, 12, 1), "REVISION_MENSUAL", "PENDIENTE", null);
        Recordatorio completado = new Recordatorio("rec-c", "pac-1",
                LocalDate.of(2026, 11, 1), "REVISION_MENSUAL", "COMPLETADO", "Ok");

        when(recordatorioRepository.findByEstado("PENDIENTE")).thenReturn(List.of(pendiente));
        when(recordatorioRepository.findByEstado("COMPLETADO")).thenReturn(List.of(completado));
        when(recordatorioRepository.findAll()).thenReturn(List.of(pendiente, completado));

        assertThat(servicio.listarRecordatorios(null)).extracting(RecordatorioDTO::getId).containsExactly("rec-p");
        assertThat(servicio.listarRecordatorios(" pendiente ")).extracting(RecordatorioDTO::getId).containsExactly("rec-p");
        assertThat(servicio.listarRecordatorios("COMPLETADO")).extracting(RecordatorioDTO::getId).containsExactly("rec-c");
        assertThat(servicio.listarRecordatorios("todos")).extracting(RecordatorioDTO::getId).containsExactly("rec-p", "rec-c");
    }

    @Test
    void listarRecordatorios_estadoInvalido_lanzaExcepcion() {
        assertThatThrownBy(() -> servicio.listarRecordatorios("ARCHIVADO"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(recordatorioRepository);
    }
}
