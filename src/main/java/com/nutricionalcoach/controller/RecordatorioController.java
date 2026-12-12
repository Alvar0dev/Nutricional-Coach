package com.nutricionalcoach.controller;

import com.nutricionalcoach.dto.RecordatorioDTO;
import com.nutricionalcoach.dto.RecordatorioFeedbackDTO;
import com.nutricionalcoach.service.RecordatorioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador de recordatorios de alerta.
 * Implementa GET /api/v1/recordatorios (filtrable por estado: PENDIENTE por defecto, COMPLETADO o TODOS)
 * y PATCH /api/v1/recordatorios/{id} (actualizar feedback del paciente).
 */
@RestController
@RequestMapping("/api/v1/recordatorios")
@CrossOrigin(origins = "http://localhost:4200")
public class RecordatorioController {

    private final RecordatorioService recordatorioService;

    public RecordatorioController(RecordatorioService recordatorioService) {
        this.recordatorioService = recordatorioService;
    }

    /**
     * Lista los recordatorios filtrados por estado ({@code PENDIENTE} por defecto,
     * {@code COMPLETADO} o {@code TODOS}).
     *
     * @param estado filtro opcional de estado
     * @return 200 OK con la lista filtrada, o 400 Bad Request si {@code estado} es inválido
     */
    @GetMapping
    public ResponseEntity<List<RecordatorioDTO>> listarRecordatorios(
            @RequestParam(name = "estado", required = false, defaultValue = "PENDIENTE") String estado) {
        try {
            List<RecordatorioDTO> recordatorios = recordatorioService.listarRecordatorios(estado);
            return ResponseEntity.ok(recordatorios);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Actualiza el feedback del paciente de un recordatorio.
     *
     * @param id UUID del recordatorio
     * @param feedback datos de feedback del paciente a actualizar
     * @return 200 OK con el recordatorio actualizado, 404 Not Found si no existe
     */
    @PatchMapping("/{id}")
    public ResponseEntity<RecordatorioDTO> actualizarFeedback(@PathVariable String id,
                                                              @RequestBody RecordatorioFeedbackDTO feedback) {
        return recordatorioService.actualizarFeedback(id, feedback)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
