package com.nutricionalcoach.controller;

import com.nutricionalcoach.dto.RecordatorioDTO;
import com.nutricionalcoach.dto.RecordatorioFeedbackDTO;
import com.nutricionalcoach.service.RecordatorioService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RecordatorioControllerTest {

    @Test
    void listarRecordatorios_retorna200ConListaYFiltraPorEstado() throws Exception {
        RecordatorioService service = mock(RecordatorioService.class);
        RecordatorioDTO r1 = new RecordatorioDTO(
                "rec-1", "paciente-1", LocalDate.of(2024, 8, 1),
                "CONTROL", "PENDIENTE", null);
        RecordatorioDTO r2 = new RecordatorioDTO(
                "rec-2", "paciente-2", LocalDate.of(2024, 8, 5),
                "REVISION_MENSUAL", "COMPLETADO", "Me siento bien");
        when(service.listarRecordatorios("PENDIENTE")).thenReturn(List.of(r1));
        when(service.listarRecordatorios("COMPLETADO")).thenReturn(List.of(r2));
        when(service.listarRecordatorios("TODOS")).thenReturn(List.of(r1, r2));
        when(service.listarRecordatorios("INVALIDO")).thenThrow(new IllegalArgumentException("Estado inválido"));

        RecordatorioController controller = new RecordatorioController(service);

        ResponseEntity<List<RecordatorioDTO>> respuesta = controller.listarRecordatorios("PENDIENTE");
        assertThat(respuesta.getStatusCode().value()).isEqualTo(200);
        assertThat(respuesta.getBody()).hasSize(1);
        assertThat(respuesta.getBody().get(0).getId()).isEqualTo("rec-1");
        assertThat(respuesta.getBody().get(0).getEstado()).isEqualTo("PENDIENTE");

        ResponseEntity<List<RecordatorioDTO>> respuestaInvalida = controller.listarRecordatorios("INVALIDO");
        assertThat(respuestaInvalida.getStatusCode().value()).isEqualTo(400);

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        mockMvc.perform(get("/api/v1/recordatorios")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("rec-1"));

        mockMvc.perform(get("/api/v1/recordatorios").param("estado", "COMPLETADO")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("rec-2"));

        mockMvc.perform(get("/api/v1/recordatorios").param("estado", "TODOS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/v1/recordatorios").param("estado", "INVALIDO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void actualizarFeedback_retorna200ConRecordatorioActualizado() {
        RecordatorioService service = mock(RecordatorioService.class);
        RecordatorioFeedbackDTO feedback = new RecordatorioFeedbackDTO("Me siento con más energía");
        RecordatorioDTO actualizado = new RecordatorioDTO(
                "rec-1", "paciente-1", LocalDate.of(2024, 8, 1),
                "CONTROL", "PENDIENTE", "Me siento con más energía");
        when(service.actualizarFeedback("rec-1", feedback)).thenReturn(Optional.of(actualizado));

        RecordatorioController controller = new RecordatorioController(service);

        ResponseEntity<RecordatorioDTO> respuesta = controller.actualizarFeedback("rec-1", feedback);

        assertThat(respuesta.getStatusCode().value()).isEqualTo(200);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().getId()).isEqualTo("rec-1");
        assertThat(respuesta.getBody().getFeedbackPaciente()).isEqualTo("Me siento con más energía");
        verify(service, times(1)).actualizarFeedback("rec-1", feedback);
    }

    @Test
    void actualizarFeedback_retorna404CuandoNoExiste() {
        RecordatorioService service = mock(RecordatorioService.class);
        RecordatorioFeedbackDTO feedback = new RecordatorioFeedbackDTO("Feedback");
        when(service.actualizarFeedback("rec-inexistente", feedback)).thenReturn(Optional.empty());

        RecordatorioController controller = new RecordatorioController(service);

        ResponseEntity<RecordatorioDTO> respuesta = controller.actualizarFeedback("rec-inexistente", feedback);

        assertThat(respuesta.getStatusCode().value()).isEqualTo(404);
        assertThat(respuesta.getBody()).isNull();
        verify(service, times(1)).actualizarFeedback("rec-inexistente", feedback);
    }
}
