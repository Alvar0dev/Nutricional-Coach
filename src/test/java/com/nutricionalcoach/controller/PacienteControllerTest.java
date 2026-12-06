package com.nutricionalcoach.controller;

import com.nutricionalcoach.dto.PacienteDTO;
import com.nutricionalcoach.service.PacienteService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test para validar la protección de soft-delete en DELETE /api/v1/pacientes/{id}.
 *
 * <p>Cubre los casos descritos en el flujo de negocio del paciente:</p>
 * <ul>
 *   <li>Paciente existente → 204 No Content</li>
 *   <li>Paciente inexistente → 404 Not Found</li>
 *   <li>soft-delete invocado una vez por eliminación</li>
 * </ul>
 */
class PacienteControllerTest {

    @Test
    void deletePacienteExistente_retorna204() {
        PacienteService service = mock(PacienteService.class);
        when(service.softDeletePaciente(anyString())).thenReturn(true);

        PacienteController controller = new PacienteController(service);

        ResponseEntity<Void> respuesta = controller.deletePaciente("123e4567-e89b-12d3-a456-426614174000");

        assertThat(respuesta.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(respuesta.getStatusCode().value()).isEqualTo(204);
        verify(service, times(1)).softDeletePaciente(anyString());
    }

    @Test
    void deletePacienteInexistente_retorna404() {
        PacienteService service = mock(PacienteService.class);
        when(service.softDeletePaciente(anyString())).thenReturn(false);

        PacienteController controller = new PacienteController(service);

        ResponseEntity<Void> respuesta = controller.deletePaciente("999e4567-e89b-12d3-a456-426614174000");

        assertThat(respuesta.getStatusCode().is4xxClientError()).isTrue();
        assertThat(respuesta.getStatusCode().value()).isEqualTo(404);
        verify(service, times(1)).softDeletePaciente(anyString());
    }

    @Test
    void listarPacientes_retorna200ConSoloActivos() {
        PacienteService service = mock(PacienteService.class);
        PacienteDTO activo = new PacienteDTO("1", "Juan", "Pérez", "juan@test.com",
                "123456789", "perder peso", LocalDate.of(2024, 1, 1));
        when(service.listarPacientesActivos(1, 20)).thenReturn(List.of(activo));

        PacienteController controller = new PacienteController(service);

        ResponseEntity<List<PacienteDTO>> respuesta = controller.listarPacientes(1, 20);

        assertThat(respuesta.getStatusCode().value()).isEqualTo(200);
        assertThat(respuesta.getBody()).hasSize(1);
        assertThat(respuesta.getBody().get(0).getId()).isEqualTo("1");
        assertThat(respuesta.getBody().get(0).getNombre()).isEqualTo("Juan");
        verify(service, times(1)).listarPacientesActivos(1, 20);
    }

    @Test
    void listarPacientes_pacienteEliminadoNoAparece_retorna200ListaVacia() {  // S4
        PacienteService service = mock(PacienteService.class);
        when(service.listarPacientesActivos(1, 20)).thenReturn(List.of());

        PacienteController controller = new PacienteController(service);

        ResponseEntity<List<PacienteDTO>> respuesta = controller.listarPacientes(1, 20);

        assertThat(respuesta.getStatusCode().value()).isEqualTo(200);
        assertThat(respuesta.getBody()).isEmpty();
        verify(service, times(1)).listarPacientesActivos(1, 20);
    }

    @Test
    void crearPaciente_valido_retorna201ConIdYFechaAlta() {
        PacienteService service = mock(PacienteService.class);
        PacienteDTO creado = new PacienteDTO("1", "Juan", "Pérez", "juan@test.com",
                "123456789", "perder peso", LocalDate.of(2024, 1, 1));
        when(service.crearPaciente(any(PacienteDTO.class))).thenReturn(creado);

        PacienteController controller = new PacienteController(service);
        PacienteDTO entrada = new PacienteDTO(null, "Juan", "Pérez", "juan@test.com",
                "123456789", "perder peso", null);

        ResponseEntity<PacienteDTO> respuesta = controller.crearPaciente(entrada);

        assertThat(respuesta.getStatusCode().value()).isEqualTo(201);
        assertThat(respuesta.getBody().getId()).isEqualTo("1");
        assertThat(respuesta.getBody().getFechaAlta()).isEqualTo(LocalDate.of(2024, 1, 1));
        verify(service, times(1)).crearPaciente(entrada);
    }

    @Test
    void crearPaciente_sinNombre_retorna400yNoLlamaAlServicio() {
        PacienteService service = mock(PacienteService.class);
        PacienteController controller = new PacienteController(service);
        PacienteDTO entrada = new PacienteDTO(null, null, "Pérez", "juan@test.com",
                "123456789", "perder peso", null);

        ResponseEntity<PacienteDTO> respuesta = controller.crearPaciente(entrada);

        assertThat(respuesta.getStatusCode().value()).isEqualTo(400);
        verify(service, never()).crearPaciente(any());
    }

    @Test
    void crearPaciente_sinEmail_retorna400yNoLlamaAlServicio() {
        PacienteService service = mock(PacienteService.class);
        PacienteController controller = new PacienteController(service);
        PacienteDTO entrada = new PacienteDTO(null, "Juan", "Pérez", "",
                "123456789", "perder peso", null);

        ResponseEntity<PacienteDTO> respuesta = controller.crearPaciente(entrada);

        assertThat(respuesta.getStatusCode().value()).isEqualTo(400);
        verify(service, never()).crearPaciente(any());
    }

    @Test
    void obtenerPacientePorIdExistente_retorna200ConDto() {
        PacienteService service = mock(PacienteService.class);
        PacienteDTO dto = new PacienteDTO("1", "Juan", "Pérez", "juan@test.com",
                "123456789", "perder peso", LocalDate.of(2024, 1, 1));
        when(service.obtenerPacientePorId("1")).thenReturn(java.util.Optional.of(dto));

        PacienteController controller = new PacienteController(service);

        ResponseEntity<PacienteDTO> respuesta = controller.obtenerPacientePorId("1");

        assertThat(respuesta.getStatusCode().value()).isEqualTo(200);
        assertThat(respuesta.getBody().getId()).isEqualTo("1");
        assertThat(respuesta.getBody().getNombre()).isEqualTo("Juan");
        verify(service, times(1)).obtenerPacientePorId("1");
    }

    @Test
    void obtenerPacientePorIdInexistente_retorna404() {
        PacienteService service = mock(PacienteService.class);
        when(service.obtenerPacientePorId("no-existe")).thenReturn(java.util.Optional.empty());

        PacienteController controller = new PacienteController(service);

        ResponseEntity<PacienteDTO> respuesta = controller.obtenerPacientePorId("no-existe");

        assertThat(respuesta.getStatusCode().value()).isEqualTo(404);
        verify(service, times(1)).obtenerPacientePorId("no-existe");
    }

    @Test
    void actualizarPacienteExistente_retorna200ConDto() {
        PacienteService service = mock(PacienteService.class);
        PacienteDTO entrada = new PacienteDTO(null, "Juan Carlos", "Pérez Gómez",
                "jc@test.com", "600111222", "ganar masa", null);
        PacienteDTO actualizado = new PacienteDTO("1", "Juan Carlos", "Pérez Gómez",
                "jc@test.com", "600111222", "ganar masa", LocalDate.of(2024, 1, 1));
        when(service.actualizarPaciente(eq("1"), any(PacienteDTO.class))).thenReturn(Optional.of(actualizado));

        PacienteController controller = new PacienteController(service);

        ResponseEntity<PacienteDTO> respuesta = controller.actualizarPaciente("1", entrada);

        assertThat(respuesta.getStatusCode().value()).isEqualTo(200);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().getId()).isEqualTo("1");
        assertThat(respuesta.getBody().getNombre()).isEqualTo("Juan Carlos");
        verify(service, times(1)).actualizarPaciente("1", entrada);
    }

    @Test
    void actualizarPacienteInexistente_retorna404() {
        PacienteService service = mock(PacienteService.class);
        PacienteDTO entrada = new PacienteDTO(null, "Juan", "Pérez", "juan@test.com", null, null, null);
        when(service.actualizarPaciente(eq("no-existe"), any(PacienteDTO.class))).thenReturn(Optional.empty());

        PacienteController controller = new PacienteController(service);

        ResponseEntity<PacienteDTO> respuesta = controller.actualizarPaciente("no-existe", entrada);

        assertThat(respuesta.getStatusCode().value()).isEqualTo(404);
        verify(service, times(1)).actualizarPaciente("no-existe", entrada);
    }

    @Test
    void actualizarPacienteSinNombreOEmail_retorna400yNoLlamaAlServicio() {
        PacienteService service = mock(PacienteService.class);
        PacienteController controller = new PacienteController(service);

        ResponseEntity<PacienteDTO> sinNombre = controller.actualizarPaciente("1",
                new PacienteDTO(null, " ", "Pérez", "juan@test.com", null, null, null));
        ResponseEntity<PacienteDTO> sinEmail = controller.actualizarPaciente("1",
                new PacienteDTO(null, "Juan", "Pérez", null, null, null, null));

        assertThat(sinNombre.getStatusCode().value()).isEqualTo(400);
        assertThat(sinEmail.getStatusCode().value()).isEqualTo(400);
        verify(service, never()).actualizarPaciente(anyString(), any());
    }

    @Test
    void rutaHttpPutYCors_alineadasConOpenApi() throws Exception {
        PacienteService service = mock(PacienteService.class);
        PacienteDTO actualizado = new PacienteDTO("1", "Juan Carlos", "Pérez",
                "jc@test.com", "600111222", "mantener", LocalDate.of(2024, 1, 1));
        when(service.actualizarPaciente(eq("1"), any(PacienteDTO.class))).thenReturn(Optional.of(actualizado));
        when(service.actualizarPaciente(eq("missing"), any(PacienteDTO.class))).thenReturn(Optional.empty());

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PacienteController(service)).build();

        String body = """
                {"nombre":"Juan Carlos","apellidos":"Pérez","email":"jc@test.com","telefono":"600111222","objetivo":"mantener"}
                """;

        mockMvc.perform(put("/api/v1/pacientes/1")
                        .header("Origin", "http://localhost:4200")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"))
                .andExpect(jsonPath("$.id").value("1"))
                .andExpect(jsonPath("$.nombre").value("Juan Carlos"));

        mockMvc.perform(put("/api/v1/pacientes/missing")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());
    }
}
