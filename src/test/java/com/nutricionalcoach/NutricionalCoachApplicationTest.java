package com.nutricionalcoach;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.nutricionalcoach.model.Paciente;
import com.nutricionalcoach.model.Recordatorio;
import com.nutricionalcoach.model.Revision;
import com.nutricionalcoach.repository.PacienteRepository;
import com.nutricionalcoach.repository.RecordatorioRepository;
import com.nutricionalcoach.repository.RevisionRepository;
import com.nutricionalcoach.service.RevisionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class NutricionalCoachApplicationTest {

    private static final String FRONTEND_ORIGIN = "http://localhost:4200";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RecordatorioRepository recordatorioRepository;

    @Autowired
    private Environment environment;

    @Test
    void contextLoadsAndExecutesFullE2EFlowInH2() throws Exception {
        // 1. Listar pacientes activos inicialmente (con CORS :4200)
        mockMvc.perform(get("/api/v1/pacientes")
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND_ORIGIN));

        // 2. Alta de paciente (POST /api/v1/pacientes)
        String pacientePayload = """
                {
                  "nombre": "Ana",
                  "apellidos": "García",
                  "email": "ana.garcia@example.com",
                  "telefono": "600123456",
                  "objetivo": "Recomposición corporal"
                }
                """;

        MvcResult createPacienteResult = mockMvc.perform(post("/api/v1/pacientes")
                        .header("Origin", FRONTEND_ORIGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacientePayload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND_ORIGIN))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.fechaAlta").isNotEmpty())
                .andReturn();

        JsonNode pacienteNode = objectMapper.readTree(createPacienteResult.getResponse().getContentAsString());
        String pacienteId = pacienteNode.get("id").asText();

        // 3. Detalle y listado de paciente activo (GET /api/v1/pacientes/{id} y GET /api/v1/pacientes)
        mockMvc.perform(get("/api/v1/pacientes/" + pacienteId)
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pacienteId))
                .andExpect(jsonPath("$.email").value("ana.garcia@example.com"));

        mockMvc.perform(get("/api/v1/pacientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(pacienteId))
                .andExpect(jsonPath("$[0].nombre").value("Ana"));

        // 4. Registrar dos mediciones biométricas y listarlas (POST y GET /api/v1/pacientes/{id}/mediciones)
        String medicion1Payload = """
                {
                  "fecha": "2026-10-01",
                  "pesoKg": 72.5,
                  "grasaPct": 22.0,
                  "masaMuscularKg": 52.0,
                  "cinturaCm": 76.0
                }
                """;
        MvcResult med1Result = mockMvc.perform(post("/api/v1/pacientes/" + pacienteId + "/mediciones")
                        .header("Origin", FRONTEND_ORIGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicion1Payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND_ORIGIN))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn();
        String med1Id = objectMapper.readTree(med1Result.getResponse().getContentAsString()).get("id").asText();

        String medicion2Payload = """
                {
                  "fecha": "2026-11-01",
                  "pesoKg": 70.5,
                  "grasaPct": 20.0,
                  "masaMuscularKg": 53.2,
                  "cinturaCm": 73.5
                }
                """;
        MvcResult med2Result = mockMvc.perform(post("/api/v1/pacientes/" + pacienteId + "/mediciones")
                        .header("Origin", FRONTEND_ORIGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicion2Payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn();
        String med2Id = objectMapper.readTree(med2Result.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/pacientes/" + pacienteId + "/mediciones")
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 5. Crear revisión mensual con cálculo automático de deltas en servidor y descargar PDF
        String revisionPayload = String.format("""
                {
                  "medicionAnteriorId": "%s",
                  "medicionActualId": "%s",
                  "comentariosAjuste": "Excelente evolución en el primer mes",
                  "ajustesDieta": "Mantener 2100 kcal y subir proteína a 140g",
                  "ajustesEntreno": "Añadir cuarta sesión de fuerza torso/pierna"
                }
                """, med1Id, med2Id);

        MvcResult revResult = mockMvc.perform(post("/api/v1/pacientes/" + pacienteId + "/revisiones")
                        .header("Origin", FRONTEND_ORIGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(revisionPayload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND_ORIGIN))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.pacienteId").value(pacienteId))
                .andExpect(jsonPath("$.deltaPeso").value(-2.0))
                .andExpect(jsonPath("$.deltaGrasa").value(-2.0))
                .andExpect(jsonPath("$.deltaMusculo").value(1.2))
                .andReturn();
        String revisionId = objectMapper.readTree(revResult.getResponse().getContentAsString()).get("id").asText();

        MvcResult pdfResult = mockMvc.perform(get("/api/v1/revisiones/" + revisionId + "/pdf")
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND_ORIGIN))
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();

        byte[] pdfBytes = pdfResult.getResponse().getContentAsByteArray();
        assertThat(pdfBytes).isNotEmpty();
        assertThat(new String(pdfBytes, 0, 4)).isEqualTo("%PDF");

        try (PdfReader reader = new PdfReader(pdfBytes)) {
            String pdfText = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(pdfText).contains("Ana García");
            assertThat(pdfText).contains("ana.garcia@example.com");
            assertThat(pdfText).contains("72.50");
            assertThat(pdfText).contains("70.50");
            assertThat(pdfText).contains("-2.00");
            assertThat(pdfText).contains("Mantener 2100 kcal y subir proteína a 140g");
            assertThat(pdfText).contains("Añadir cuarta sesión de fuerza torso/pierna");
        }

        mockMvc.perform(get("/api/v1/revisiones/" + revisionId)
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pdfUrl").value("/api/v1/revisiones/" + revisionId + "/pdf"));

        byte[] cachedPdfBytes = mockMvc.perform(get("/api/v1/revisiones/" + revisionId + "/pdf")
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertThat(cachedPdfBytes).isEqualTo(pdfBytes);

        // 6. Verificar recordatorio mensual automático + actualización de feedback (GET y PATCH /api/v1/recordatorios)
        MvcResult autoRecResult = mockMvc.perform(get("/api/v1/recordatorios")
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND_ORIGIN))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].pacienteId").value(pacienteId))
                .andExpect(jsonPath("$[0].tipo").value("REVISION_MENSUAL"))
                .andExpect(jsonPath("$[0].estado").value("PENDIENTE"))
                .andExpect(jsonPath("$[0].fechaProgramada").value(LocalDate.now().plusMonths(1).toString()))
                .andReturn();
        String autoRecId = objectMapper.readTree(autoRecResult.getResponse().getContentAsString()).get(0).get("id").asText();

        mockMvc.perform(patch("/api/v1/recordatorios/" + autoRecId)
                        .header("Origin", FRONTEND_ORIGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feedbackPaciente\": \"Me siento con más energía en los entrenos\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND_ORIGIN))
                .andExpect(jsonPath("$.feedbackPaciente").value("Me siento con más energía en los entrenos"));

        Recordatorio extraRecordatorio = new Recordatorio(
                null,
                pacienteId,
                LocalDate.of(2026, 12, 1),
                "CONTROL",
                "PENDIENTE",
                null
        );
        extraRecordatorio.setId("rec-e2e-1");
        recordatorioRepository.save(extraRecordatorio);

        mockMvc.perform(get("/api/v1/recordatorios")
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(hasItem("rec-e2e-1")));

        Recordatorio completedRecordatorio = new Recordatorio(
                null,
                pacienteId,
                LocalDate.of(2026, 11, 1),
                "REVISION_MENSUAL",
                "COMPLETADO",
                "Revisión completada"
        );
        completedRecordatorio.setId("rec-e2e-comp");
        recordatorioRepository.save(completedRecordatorio);

        mockMvc.perform(get("/api/v1/recordatorios").param("estado", "COMPLETADO")
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND_ORIGIN))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("rec-e2e-comp"))
                .andExpect(jsonPath("$[0].estado").value("COMPLETADO"));

        mockMvc.perform(get("/api/v1/recordatorios").param("estado", "TODOS")
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[*].id").value(hasItem("rec-e2e-1")))
                .andExpect(jsonPath("$[*].id").value(hasItem("rec-e2e-comp")));

        mockMvc.perform(get("/api/v1/recordatorios").param("estado", "INVALIDO")
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isBadRequest());

        // 7. Soft-delete del paciente (DELETE /api/v1/pacientes/{id})
        mockMvc.perform(delete("/api/v1/pacientes/" + pacienteId)
                        .header("Origin", FRONTEND_ORIGIN))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND_ORIGIN));

        mockMvc.perform(get("/api/v1/pacientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void resolvesCloudEnvironmentPlaceholdersWithH2Fallback() {
        assertThat(environment.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:h2:mem:nutricionaldb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE");
        assertThat(environment.getProperty("spring.datasource.username"))
                .isEqualTo("sa");
        assertThat(environment.getProperty("spring.datasource.driverClassName"))
                .isEqualTo("org.h2.Driver");
        assertThat(environment.getProperty("aws.region"))
                .isEqualTo("eu-west-1");
        assertThat(environment.getProperty("aws.accessKeyId")).isNotNull();
        assertThat(environment.getProperty("aws.secretAccessKey")).isNotNull();
    }

    @Test
    void generarPdfRevision_persistePdfUrlConReferenciasNulasInexistentesYPacienteSoftDeleted(
            @Autowired RevisionRepository revisionRepository,
            @Autowired PacienteRepository pacienteRepository,
            @Autowired RevisionService revisionService) throws Exception {
        try {
            Revision nullRefs = revisionRepository.save(new Revision(
                    "rev-e2e-null-refs", null, null, null,
                    null, null, null, null, null, null, null, null));
            byte[] nullRefsPdf = revisionService.generarPdfRevision(nullRefs.getId());
            assertThat(nullRefsPdf).isNotEmpty();
            assertThat(revisionRepository.findById(nullRefs.getId()).orElseThrow().getPdfUrl())
                    .isEqualTo("/api/v1/revisiones/rev-e2e-null-refs/pdf");

            Paciente baja = new Paciente("pac-e2e-baja", "Marco", "Polo", "marco@e2e.test", "600111222",
                    "Mantenimiento", LocalDate.of(2026, 8, 1));
            baja.softDelete();
            pacienteRepository.save(baja);
            Revision hist = revisionRepository.save(new Revision(
                    "rev-e2e-baja", baja.getId(), "missing-m1", "missing-m2",
                    0.0, 0.0, 0.0, "Histórico", null, null, null, LocalDate.of(2026, 11, 7)));

            byte[] histPdf = mockMvc.perform(get("/api/v1/revisiones/" + hist.getId() + "/pdf"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                    .andReturn().getResponse().getContentAsByteArray();
            try (PdfReader reader = new PdfReader(histPdf)) {
                String text = new PdfTextExtractor(reader).getTextFromPage(1);
                assertThat(text).contains("Marco Polo", "marco@e2e.test", "-");
            }
            assertThat(revisionRepository.findById(hist.getId()).orElseThrow().getPdfUrl())
                    .isEqualTo("/api/v1/revisiones/rev-e2e-baja/pdf");
        } finally {
            revisionRepository.deleteById("rev-e2e-null-refs");
            revisionRepository.deleteById("rev-e2e-baja");
            pacienteRepository.deleteById("pac-e2e-baja");
        }
    }
}
