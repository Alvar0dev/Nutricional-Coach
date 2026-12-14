package com.nutricionalcoach.service;

import com.nutricionalcoach.dto.RecordatorioDTO;
import com.nutricionalcoach.dto.RecordatorioFeedbackDTO;
import com.nutricionalcoach.model.Recordatorio;
import com.nutricionalcoach.repository.RecordatorioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Implementación del servicio de recordatorios.
 * Lista los recordatorios filtrables por estado (PENDIENTE por defecto), actualiza el
 * feedback del paciente y programa alertas mensuales automáticas.
 */
@Service
public class RecordatorioServiceImpl implements RecordatorioService {

    private static final String TIPO_REVISION_MENSUAL = "REVISION_MENSUAL";
    private static final String ESTADO_PENDIENTE = "PENDIENTE";
    private static final String ESTADO_COMPLETADO = "COMPLETADO";
    private static final String ESTADO_TODOS = "TODOS";

    private final RecordatorioRepository recordatorioRepository;

    public RecordatorioServiceImpl(RecordatorioRepository recordatorioRepository) {
        this.recordatorioRepository = recordatorioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecordatorioDTO> listarRecordatoriosPendientes() {
        return listarRecordatorios(ESTADO_PENDIENTE);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecordatorioDTO> listarRecordatorios(String estado) {
        String filtro = (estado == null || estado.isBlank())
                ? ESTADO_PENDIENTE
                : estado.trim().toUpperCase(Locale.ROOT);
        List<Recordatorio> resultados = switch (filtro) {
            case ESTADO_PENDIENTE -> recordatorioRepository.findByEstado(ESTADO_PENDIENTE);
            case ESTADO_COMPLETADO -> recordatorioRepository.findByEstado(ESTADO_COMPLETADO);
            case ESTADO_TODOS -> recordatorioRepository.findAll();
            default -> throw new IllegalArgumentException("Estado de recordatorio inválido: " + estado);
        };
        return resultados.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Optional<RecordatorioDTO> actualizarFeedback(String id, RecordatorioFeedbackDTO feedback) {
        Optional<Recordatorio> recordatorio = recordatorioRepository.findById(id);
        if (recordatorio.isEmpty()) {
            return Optional.empty();
        }
        Recordatorio r = recordatorio.get();
        r.setFeedbackPaciente(feedback.getFeedbackPaciente());
        return Optional.of(toDto(recordatorioRepository.save(r)));
    }

    @Override
    @Transactional
    public RecordatorioDTO programarSeguimientoMensual(String pacienteId, LocalDate fechaBase) {
        if (pacienteId == null || pacienteId.isBlank()) {
            throw new IllegalArgumentException("El paciente es obligatorio");
        }
        LocalDate base = (fechaBase != null) ? fechaBase : LocalDate.now();
        LocalDate proximaFecha = base.plusMonths(1);

        List<Recordatorio> pendientes = recordatorioRepository.findByPacienteIdAndTipoAndEstado(
                pacienteId, TIPO_REVISION_MENSUAL, ESTADO_PENDIENTE);

        Recordatorio conservar = selectLatestCurrentOrFutureReminder(pendientes, proximaFecha);
        closeStaleReminders(pendientes, conservar);
        if (conservar != null) {
            return toDto(conservar);
        }

        Recordatorio nuevo = new Recordatorio();
        nuevo.setPacienteId(pacienteId);
        nuevo.setFechaProgramada(proximaFecha);
        nuevo.setTipo(TIPO_REVISION_MENSUAL);
        nuevo.setEstado(ESTADO_PENDIENTE);
        return toDto(recordatorioRepository.save(nuevo));
    }

    private Recordatorio selectLatestCurrentOrFutureReminder(List<Recordatorio> pendientes, LocalDate proximaFecha) {
        Recordatorio conservar = null;
        for (Recordatorio pendiente : pendientes) {
            LocalDate fecha = pendiente.getFechaProgramada();
            if (fecha == null || fecha.isBefore(proximaFecha)) {
                continue;
            }
            if (conservar == null || fecha.isAfter(conservar.getFechaProgramada())) {
                conservar = pendiente;
            }
        }
        return conservar;
    }

    private void closeStaleReminders(List<Recordatorio> pendientes, Recordatorio conservar) {
        for (Recordatorio pendiente : pendientes) {
            if (pendiente != conservar) {
                pendiente.setEstado(ESTADO_COMPLETADO);
                recordatorioRepository.save(pendiente);
            }
        }
    }

    private RecordatorioDTO toDto(Recordatorio recordatorio) {
        return new RecordatorioDTO(
                recordatorio.getId(),
                recordatorio.getPacienteId(),
                recordatorio.getFechaProgramada(),
                recordatorio.getTipo(),
                recordatorio.getEstado(),
                recordatorio.getFeedbackPaciente());
    }
}
