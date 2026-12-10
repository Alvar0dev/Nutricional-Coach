package com.nutricionalcoach.service;

import com.nutricionalcoach.dto.RecordatorioDTO;
import com.nutricionalcoach.dto.RecordatorioFeedbackDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Servicio de recordatorios de alerta para pacientes.
 * Permite listar los recordatorios pendientes (estado PENDIENTE), actualizar
 * el feedback del paciente y programar recordatorios mensuales automáticos.
 */
public interface RecordatorioService {

    /**
     * Lista los recordatorios pendientes.
     *
     * @return lista de RecordatorioDTO con estado PENDIENTE (vacía si no hay ninguno)
     */
    List<RecordatorioDTO> listarRecordatoriosPendientes();

    /**
     * Actualiza el feedback del paciente de un recordatorio existente.
     *
     * @param id UUID del recordatorio
     * @param feedback datos de feedback del paciente a actualizar
     * @return Optional con el RecordatorioDTO actualizado, o vacío si no existe el recordatorio
     */
    Optional<RecordatorioDTO> actualizarFeedback(String id, RecordatorioFeedbackDTO feedback);

    /**
     * Programa (de forma idempotente) el seguimiento mensual para un mes después
     * de {@code fechaBase}, cerrando recordatorios mensuales pendientes de ciclos previos.
     *
     * @param pacienteId UUID del paciente
     * @param fechaBase fecha de alta o de la última revisión (si es nula usa hoy)
     * @return RecordatorioDTO pendiente para la próxima revisión mensual
     */
    RecordatorioDTO programarSeguimientoMensual(String pacienteId, LocalDate fechaBase);
}
