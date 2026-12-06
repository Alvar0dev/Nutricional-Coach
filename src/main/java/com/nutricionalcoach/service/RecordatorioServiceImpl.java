package com.nutricionalcoach.service;

import com.nutricionalcoach.dto.RecordatorioDTO;
import com.nutricionalcoach.dto.RecordatorioFeedbackDTO;
import com.nutricionalcoach.model.Recordatorio;
import com.nutricionalcoach.repository.RecordatorioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Implementación del servicio de recordatorios.
 * Lista los recordatorios pendientes (estado PENDIENTE), actualiza el
 * feedback del paciente y programa alertas mensuales automáticas.
 */
@Service
public class RecordatorioServiceImpl implements RecordatorioService {

    private static final String TIPO_REVISION_MENSUAL = "REVISION_MENSUAL";
    private static final String ESTADO_PENDIENTE = "PENDIENTE";
    private static final String ESTADO_COMPLETADO = "COMPLETADO";

    private final RecordatorioRepository recordatorioRepository;

    public RecordatorioServiceImpl(RecordatorioRepository recordatorioRepository) {
        this.recordatorioRepository = recordatorioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecordatorioDTO> listarRecordatoriosPendientes() {
        return recordatorioRepository.findByEstado(ESTADO_PENDIENTE).stream()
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

        Recordatorio existenteMismaFecha = null;
        for (Recordatorio pendiente : pendientes) {
            if (proximaFecha.equals(pendiente.getFechaProgramada()) && existenteMismaFecha == null) {
                existenteMismaFecha = pendiente;
            } else {
                pendiente.setEstado(ESTADO_COMPLETADO);
                recordatorioRepository.save(pendiente);
            }
        }
        if (existenteMismaFecha != null) {
            return toDto(existenteMismaFecha);
        }

        Recordatorio nuevo = new Recordatorio();
        nuevo.setPacienteId(pacienteId);
        nuevo.setFechaProgramada(proximaFecha);
        nuevo.setTipo(TIPO_REVISION_MENSUAL);
        nuevo.setEstado(ESTADO_PENDIENTE);
        return toDto(recordatorioRepository.save(nuevo));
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
