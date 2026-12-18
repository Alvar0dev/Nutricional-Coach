package com.nutricionalcoach.service;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.nutricionalcoach.dto.RevisionDTO;
import com.nutricionalcoach.model.MedicionBiometrica;
import com.nutricionalcoach.model.Paciente;
import com.nutricionalcoach.model.Revision;
import com.nutricionalcoach.repository.MedicionBiometricaRepository;
import com.nutricionalcoach.repository.PacienteRepository;
import com.nutricionalcoach.repository.RevisionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RevisionServiceImplTest {

    @Mock
    private RevisionRepository revisionRepository;

    @Spy
    private PdfStorageService pdfStorageService = new LocalPdfStorageService();

    @Mock
    private MedicionBiometricaRepository medicionBiometricaRepository;

    @Mock
    private RecordatorioService recordatorioService;

    @Mock
    private PacienteRepository pacienteRepository;

    @Spy
    private RevisionPdfGenerator revisionPdfGenerator = new RevisionPdfGenerator();

    @InjectMocks
    private RevisionServiceImpl servicio;

    @Test
    void crearRevisionValida_guardaYRetornaDto() {
        when(medicionBiometricaRepository.findById("med-1")).thenReturn(Optional.of(
                new MedicionBiometrica("med-1", "paciente-1", LocalDate.of(2024, 6, 1), 78.0, 19.5, 58.0, 82.0)));
        when(medicionBiometricaRepository.findById("med-2")).thenReturn(Optional.of(
                new MedicionBiometrica("med-2", "paciente-1", LocalDate.of(2024, 7, 1), 76.5, 19.0, 58.5, 80.5)));

        RevisionDTO dto = new RevisionDTO(
                null, "paciente-1", "med-1", "med-2",
                -1.5, -0.5, 0.5,
                "mejora general", "más proteínas", "más cardio",
                null, LocalDate.of(2024, 7, 1));
        when(revisionRepository.save(any(Revision.class))).thenAnswer(invocation -> {
            Revision r = invocation.getArgument(0);
            r.setId("rev-1");
            return r;
        });

        RevisionDTO resultado = servicio.crearRevision(dto);

        assertThat(resultado.getId()).isEqualTo("rev-1");
        assertThat(resultado.getPacienteId()).isEqualTo("paciente-1");
        assertThat(resultado.getDeltaPeso()).isEqualTo(-1.5);
        assertThat(resultado.getFechaRevision()).isEqualTo(LocalDate.of(2024, 7, 1));
        verify(revisionRepository, times(1)).save(any(Revision.class));
        verify(recordatorioService, times(1)).programarSeguimientoMensual("paciente-1", LocalDate.of(2024, 7, 1));
    }

    @Test
    void crearRevisionSinPaciente_lanzaExcepcion() {
        RevisionDTO dto = new RevisionDTO(
                null, null, "med-1", "med-2",
                -1.5, -0.5, 0.5, null, null, null, null, LocalDate.now());

        assertThatThrownBy(() -> servicio.crearRevision(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("El paciente es obligatorio");
        verify(revisionRepository, never()).save(any());
    }

    @Test
    void crearRevisionNula_lanzaExcepcion() {
        assertThatThrownBy(() -> servicio.crearRevision(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("La revisión no puede ser nula");
    }

    @Test
    void listarRevisiones_devuelveLista() {
        Revision r1 = new Revision();
        r1.setId("rev-1"); r1.setPacienteId("paciente-1");
        r1.setFechaRevision(LocalDate.of(2024, 7, 1));
        Revision r2 = new Revision();
        r2.setId("rev-2"); r2.setPacienteId("paciente-1");
        r2.setFechaRevision(LocalDate.of(2024, 8, 1));
        when(revisionRepository.findAll()).thenReturn(List.of(r1, r2));

        List<RevisionDTO> resultado = servicio.listarRevisiones();

        assertThat(resultado).hasSize(2);
        assertThat(resultado.get(0).getId()).isEqualTo("rev-1");
        assertThat(resultado.get(1).getId()).isEqualTo("rev-2");
        verify(revisionRepository, times(1)).findAll();
    }

    @Test
    void obtenerRevisionExistente_devuelveDto() {
        Revision r = new Revision();
        r.setId("rev-1"); r.setPacienteId("paciente-1");
        r.setFechaRevision(LocalDate.of(2024, 7, 1));
        when(revisionRepository.findById("rev-1")).thenReturn(Optional.of(r));

        RevisionDTO resultado = servicio.obtenerRevisionPorId("rev-1");

        assertThat(resultado).isNotNull();
        assertThat(resultado.getId()).isEqualTo("rev-1");
        assertThat(resultado.getPacienteId()).isEqualTo("paciente-1");
    }

    @Test
    void obtenerRevisionInexistente_devuelveNulo() {
        when(revisionRepository.findById("rev-999")).thenReturn(Optional.empty());

        RevisionDTO resultado = servicio.obtenerRevisionPorId("rev-999");

        assertThat(resultado).isNull();
    }

    @Test
    void generarPdfRevisionExistente_devuelveBytes() {
        Revision r = new Revision();
        r.setId("rev-1"); r.setPacienteId("paciente-1");
        r.setFechaRevision(LocalDate.of(2024, 7, 1));
        r.setDeltaPeso(-1.5); r.setDeltaGrasa(-0.5); r.setDeltaMusculo(0.5);
        r.setAjustesDieta("más proteínas"); r.setAjustesEntreno("más cardio");
        r.setComentariosAjuste("mejora general");
        when(revisionRepository.findById("rev-1")).thenReturn(Optional.of(r));

        byte[] pdf = servicio.generarPdfRevision("rev-1");

        assertThat(pdf).isNotNull();
        assertThat(pdf.length).isGreaterThan(0);
        verify(revisionRepository, times(1)).findById("rev-1");
    }

    @Test
    void generarPdfRevisionInexistente_devuelveNulo() {
        when(revisionRepository.findById("rev-999")).thenReturn(Optional.empty());
        byte[] pdf = servicio.generarPdfRevision("rev-999");
        assertThat(pdf).isNull();
    }

    @Test
    void crearRevisionConMediciones_calculaDeltasAutomaticamenteYProgramaRecordatorio() {
        when(medicionBiometricaRepository.findById("med-ant")).thenReturn(Optional.of(
                new MedicionBiometrica("med-ant", "paciente-1", LocalDate.of(2026, 10, 1), 74.1, 20.5, 55.0, 81.0)));
        when(medicionBiometricaRepository.findById("med-act")).thenReturn(Optional.of(
                new MedicionBiometrica("med-act", "paciente-1", LocalDate.of(2026, 11, 1), 72.3, 19.2, 56.4, 79.0)));
        when(revisionRepository.save(any(Revision.class))).thenAnswer(inv -> {
            Revision r = inv.getArgument(0);
            r.setId("rev-auto");
            return r;
        });

        RevisionDTO entrada = new RevisionDTO(
                null, "paciente-1", "med-ant", "med-act",
                null, null, null,
                "buena evolución", "2200 kcal", "4 días fuerza",
                null, LocalDate.of(2026, 11, 2));

        RevisionDTO resultado = servicio.crearRevision(entrada);

        assertThat(resultado.getDeltaPeso()).isEqualTo(-1.8);
        assertThat(resultado.getDeltaGrasa()).isEqualTo(-1.3);
        assertThat(resultado.getDeltaMusculo()).isEqualTo(1.4);
        verify(recordatorioService, times(1)).programarSeguimientoMensual("paciente-1", LocalDate.of(2026, 11, 2));
    }

    @Test
    void crearRevisionConMedicionInvalidaOOtroPaciente_lanzaExcepcion() {
        RevisionDTO soloUna = new RevisionDTO(
                null, "paciente-1", "med-ant", null,
                null, null, null, null, null, null, null, LocalDate.of(2026, 11, 2));

        assertThatThrownBy(() -> servicio.crearRevision(soloUna))
                .isInstanceOf(IllegalArgumentException.class);

        when(medicionBiometricaRepository.findById("med-ant")).thenReturn(Optional.of(
                new MedicionBiometrica("med-ant", "otro-paciente", LocalDate.of(2026, 10, 1), 74.1, 20.5, 55.0, 81.0)));
        when(medicionBiometricaRepository.findById("med-act")).thenReturn(Optional.of(
                new MedicionBiometrica("med-act", "paciente-1", LocalDate.of(2026, 11, 1), 72.3, 19.2, 56.4, 79.0)));

        RevisionDTO otroPaciente = new RevisionDTO(
                null, "paciente-1", "med-ant", "med-act",
                null, null, null, null, null, null, null, LocalDate.of(2026, 11, 2));

        assertThatThrownBy(() -> servicio.crearRevision(otroPaciente))
                .isInstanceOf(IllegalArgumentException.class);
        verify(revisionRepository, never()).save(any());
        verify(recordatorioService, never()).programarSeguimientoMensual(anyString(), any());
    }

    @Test
    void crearRevisionSinMediciones_conservaDeltasManualesYProgramaRecordatorio() {
        when(revisionRepository.save(any(Revision.class))).thenAnswer(inv -> {
            Revision r = inv.getArgument(0);
            r.setId("rev-manual");
            return r;
        });

        RevisionDTO entrada = new RevisionDTO(
                null, "paciente-1", null, null,
                -0.8, -0.4, 0.3,
                "ajuste manual", "dieta", "entreno",
                null, LocalDate.of(2026, 11, 5));

        RevisionDTO resultado = servicio.crearRevision(entrada);

        assertThat(resultado.getDeltaPeso()).isEqualTo(-0.8);
        assertThat(resultado.getDeltaGrasa()).isEqualTo(-0.4);
        assertThat(resultado.getDeltaMusculo()).isEqualTo(0.3);
        verifyNoInteractions(medicionBiometricaRepository);
        verify(recordatorioService, times(1)).programarSeguimientoMensual("paciente-1", LocalDate.of(2026, 11, 5));
    }

    @Test
    void crearRevisionConMedicionInexistente_lanzaExcepcion() {
        when(medicionBiometricaRepository.findById("med-missing")).thenReturn(Optional.empty());
        RevisionDTO faltaAnterior = new RevisionDTO(
                null, "paciente-1", "med-missing", "med-act",
                null, null, null, null, null, null, null, LocalDate.of(2026, 11, 6));

        assertThatThrownBy(() -> servicio.crearRevision(faltaAnterior))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("La medición anterior no existe");

        when(medicionBiometricaRepository.findById("med-ant")).thenReturn(Optional.of(
                new MedicionBiometrica("med-ant", "paciente-1", LocalDate.of(2026, 10, 1), 74.0, 20.0, 55.0, 81.0)));
        when(medicionBiometricaRepository.findById("med-act-missing")).thenReturn(Optional.empty());
        RevisionDTO faltaActual = new RevisionDTO(
                null, "paciente-1", "med-ant", "med-act-missing",
                null, null, null, null, null, null, null, LocalDate.of(2026, 11, 6));

        assertThatThrownBy(() -> servicio.crearRevision(faltaActual))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("La medición actual no existe");
        verify(revisionRepository, never()).save(any());
        verify(recordatorioService, never()).programarSeguimientoMensual(anyString(), any());
    }

    @Test
    void crearRevisionConMasaMuscularParcialONula_aplicaCeroYFallback() {
        when(medicionBiometricaRepository.findById("med-ant-null-musc")).thenReturn(Optional.of(
                new MedicionBiometrica("med-ant-null-musc", "paciente-1", LocalDate.of(2026, 10, 1), 75.0, 20.0, null, 82.0)));
        when(medicionBiometricaRepository.findById("med-act-musc")).thenReturn(Optional.of(
                new MedicionBiometrica("med-act-musc", "paciente-1", LocalDate.of(2026, 11, 1), 73.5, 19.0, 56.2, 80.0)));
        when(revisionRepository.save(any(Revision.class))).thenAnswer(inv -> inv.getArgument(0));

        RevisionDTO parcial = new RevisionDTO(
                null, "paciente-1", "med-ant-null-musc", "med-act-musc",
                null, null, null, null, null, null, null, LocalDate.of(2026, 11, 2));

        RevisionDTO resultadoParcial = servicio.crearRevision(parcial);

        assertThat(resultadoParcial.getDeltaPeso()).isEqualTo(-1.5);
        assertThat(resultadoParcial.getDeltaGrasa()).isEqualTo(-1.0);
        assertThat(resultadoParcial.getDeltaMusculo()).isEqualTo(56.2);

        when(medicionBiometricaRepository.findById("med-ant-both-null")).thenReturn(Optional.of(
                new MedicionBiometrica("med-ant-both-null", "paciente-1", LocalDate.of(2026, 10, 1), null, 20.0, null, 82.0)));
        when(medicionBiometricaRepository.findById("med-act-both-null")).thenReturn(Optional.of(
                new MedicionBiometrica("med-act-both-null", "paciente-1", LocalDate.of(2026, 11, 1), 73.5, null, null, 80.0)));

        RevisionDTO fallback = new RevisionDTO(
                null, "paciente-1", "med-ant-both-null", "med-act-both-null",
                -1.1, -0.5, 0.4, null, null, null, null, LocalDate.of(2026, 11, 3));

        RevisionDTO resultadoFallback = servicio.crearRevision(fallback);

        assertThat(resultadoFallback.getDeltaPeso()).isEqualTo(-1.1);
        assertThat(resultadoFallback.getDeltaGrasa()).isEqualTo(-0.5);
        assertThat(resultadoFallback.getDeltaMusculo()).isEqualTo(0.4);
    }

    @Test
    void generarPdfRevisionConPacienteYMediciones_delegaAlGeneradorYPersistePdfUrlConCache() throws Exception {
        Paciente paciente = new Paciente(
                "pac-rich", "Carlos", "Méndez",
                "carlos@nutricional.test", "611223344",
                "Definición", LocalDate.of(2026, 9, 1));
        MedicionBiometrica anterior = new MedicionBiometrica(
                "med-ant", "pac-rich", LocalDate.of(2026, 10, 1), 78.0, 19.5, 58.0, 82.0);
        MedicionBiometrica actual = new MedicionBiometrica(
                "med-act", "pac-rich", LocalDate.of(2026, 11, 1), 76.5, 18.0, 58.6, 80.0);
        Revision revision = new Revision(
                "rev-rich", "pac-rich", "med-ant", "med-act",
                -1.5, -1.5, 0.6,
                "Muy buena adherencia", "2250 kcal", "4 días fuerza",
                null, LocalDate.of(2026, 11, 2));

        when(revisionRepository.findById("rev-rich")).thenReturn(Optional.of(revision));
        when(pacienteRepository.findById("pac-rich")).thenReturn(Optional.of(paciente));
        when(medicionBiometricaRepository.findById("med-ant")).thenReturn(Optional.of(anterior));
        when(medicionBiometricaRepository.findById("med-act")).thenReturn(Optional.of(actual));
        when(revisionRepository.save(any(Revision.class))).thenAnswer(inv -> inv.getArgument(0));

        byte[] firstCall = servicio.generarPdfRevision("rev-rich");

        assertThat(firstCall).isNotNull();
        assertThat(new String(firstCall, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        try (PdfReader reader = new PdfReader(firstCall)) {
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(text).contains("Carlos Méndez");
            assertThat(text).contains("carlos@nutricional.test");
            assertThat(text).contains("78.00");
            assertThat(text).contains("76.50");
            assertThat(text).contains("-1.50");
            assertThat(text).contains("2250 kcal");
            assertThat(text).contains("4 días fuerza");
        }

        assertThat(revision.getPdfUrl()).isEqualTo("/api/v1/revisiones/rev-rich/pdf");
        verify(revisionPdfGenerator, times(1)).generate(revision, paciente, anterior, actual);
        verify(pdfStorageService, times(1)).storePdf("rev-rich", firstCall);
        verify(revisionRepository, times(1)).save(revision);

        byte[] secondCall = servicio.generarPdfRevision("rev-rich");

        assertThat(secondCall).isEqualTo(firstCall);
        verify(revisionPdfGenerator, times(1)).generate(any(), any(), any(), any());
        verify(pdfStorageService, times(1)).storePdf(anyString(), any());
        verify(revisionRepository, times(1)).save(any());
    }

    @Test
    void generarPdfRevision_conCachePrevio_devuelveBytesSinRegenerarNiGuardar() {
        Revision revision = new Revision();
        revision.setId("rev-cached");
        revision.setPacienteId("pac-1");
        revision.setMedicionAnteriorId("med-1");
        revision.setMedicionActualId("med-2");
        revision.setPdfUrl("s3://nutricional-coach-pdfs/revisiones/revision-rev-cached.pdf");

        byte[] cachedBytes = "%PDF-1.4-cached".getBytes(StandardCharsets.UTF_8);
        when(revisionRepository.findById("rev-cached")).thenReturn(Optional.of(revision));
        doReturn(Optional.of(cachedBytes)).when(pdfStorageService).loadPdf("rev-cached");

        byte[] result = servicio.generarPdfRevision("rev-cached");

        assertThat(result).isEqualTo(cachedBytes);
        verifyNoInteractions(pacienteRepository, medicionBiometricaRepository, revisionPdfGenerator);
        verify(pdfStorageService, never()).storePdf(anyString(), any());
        verify(revisionRepository, never()).save(any());
    }

    @Test
    void generarPdfRevision_conConstructoresLegados_mantieneCompatibilidadYPersistePdfUrl() {
        Revision r1 = new Revision();
        r1.setId("rev-ctor-1");
        r1.setPacienteId("pac-missing");
        when(revisionRepository.findById("rev-ctor-1")).thenReturn(Optional.of(r1));
        when(revisionRepository.save(r1)).thenReturn(r1);

        RevisionServiceImpl ctor1 = new RevisionServiceImpl(revisionRepository);
        byte[] pdf1 = ctor1.generarPdfRevision("rev-ctor-1");
        assertThat(pdf1).isNotEmpty();
        assertThat(r1.getPdfUrl()).isEqualTo("/api/v1/revisiones/rev-ctor-1/pdf");
        verify(revisionRepository, times(1)).save(r1);

        PdfStorageService customStorage = mock(PdfStorageService.class);
        when(customStorage.loadPdf("rev-ctor-2")).thenReturn(Optional.empty());
        when(customStorage.storePdf(eq("rev-ctor-2"), any(byte[].class)))
                .thenReturn("s3://bucket/revisiones/revision-rev-ctor-2.pdf");
        Revision r2 = new Revision();
        r2.setId("rev-ctor-2");
        r2.setPacienteId("pac-2");
        when(revisionRepository.findById("rev-ctor-2")).thenReturn(Optional.of(r2));

        RevisionServiceImpl ctor2 = new RevisionServiceImpl(revisionRepository, customStorage);
        byte[] pdf2 = ctor2.generarPdfRevision("rev-ctor-2");
        assertThat(pdf2).isNotEmpty();
        assertThat(r2.getPdfUrl()).isEqualTo("s3://bucket/revisiones/revision-rev-ctor-2.pdf");
        verify(revisionRepository, times(1)).save(r2);

        PdfStorageService storage4 = mock(PdfStorageService.class);
        when(storage4.loadPdf("rev-ctor-4")).thenReturn(Optional.empty());
        when(storage4.storePdf(eq("rev-ctor-4"), any(byte[].class)))
                .thenReturn("/api/v1/revisiones/rev-ctor-4/pdf");
        Revision r4 = new Revision();
        r4.setId("rev-ctor-4");
        r4.setPacienteId("pac-4");
        when(revisionRepository.findById("rev-ctor-4")).thenReturn(Optional.of(r4));

        RevisionServiceImpl ctor4 = new RevisionServiceImpl(
                revisionRepository, storage4, medicionBiometricaRepository, recordatorioService);
        byte[] pdf4 = ctor4.generarPdfRevision("rev-ctor-4");
        assertThat(pdf4).isNotEmpty();
        assertThat(r4.getPdfUrl()).isEqualTo("/api/v1/revisiones/rev-ctor-4/pdf");
        verify(revisionRepository, times(1)).save(r4);
    }

    @Test
    void generarPdfRevision_cuandoPdfUrlCambiaTrasStore_actualizaYPersisteNuevaUrl() {
        Revision revision = new Revision();
        revision.setId("rev-s3-upgrade");
        revision.setPacienteId("pac-1");
        revision.setPdfUrl("/api/v1/revisiones/rev-s3-upgrade/pdf");

        when(revisionRepository.findById("rev-s3-upgrade")).thenReturn(Optional.of(revision));
        when(pacienteRepository.findById("pac-1")).thenReturn(Optional.empty());
        doReturn(Optional.empty()).when(pdfStorageService).loadPdf("rev-s3-upgrade");
        doReturn("s3://nutricional-coach-pdfs/revisiones/revision-rev-s3-upgrade.pdf")
                .when(pdfStorageService).storePdf(eq("rev-s3-upgrade"), any(byte[].class));

        byte[] pdf = servicio.generarPdfRevision("rev-s3-upgrade");

        assertThat(pdf).isNotEmpty();
        assertThat(revision.getPdfUrl()).isEqualTo("s3://nutricional-coach-pdfs/revisiones/revision-rev-s3-upgrade.pdf");
        verify(revisionRepository, times(1)).save(revision);
    }

    @Test
    void generarPdfRevision_noSobreescribeNiGuardaSiStoreDevuelveNuloBlancoOIgual() {
        Revision blankStore = new Revision();
        blankStore.setId("rev-blank-store");
        blankStore.setPdfUrl("/existing/url");
        when(revisionRepository.findById("rev-blank-store")).thenReturn(Optional.of(blankStore));
        doReturn(Optional.empty()).when(pdfStorageService).loadPdf("rev-blank-store");
        doReturn("   ").when(pdfStorageService).storePdf(eq("rev-blank-store"), any());

        servicio.generarPdfRevision("rev-blank-store");
        assertThat(blankStore.getPdfUrl()).isEqualTo("/existing/url");

        Revision nullStore = new Revision();
        nullStore.setId("rev-null-store");
        nullStore.setPdfUrl("/existing/url-2");
        when(revisionRepository.findById("rev-null-store")).thenReturn(Optional.of(nullStore));
        doReturn(Optional.empty()).when(pdfStorageService).loadPdf("rev-null-store");
        doReturn(null).when(pdfStorageService).storePdf(eq("rev-null-store"), any());

        servicio.generarPdfRevision("rev-null-store");
        assertThat(nullStore.getPdfUrl()).isEqualTo("/existing/url-2");

        Revision sameStore = new Revision();
        sameStore.setId("rev-same-store");
        sameStore.setPdfUrl("/api/v1/revisiones/rev-same-store/pdf");
        when(revisionRepository.findById("rev-same-store")).thenReturn(Optional.of(sameStore));
        doReturn(Optional.empty()).when(pdfStorageService).loadPdf("rev-same-store");
        doReturn("/api/v1/revisiones/rev-same-store/pdf")
                .when(pdfStorageService).storePdf(eq("rev-same-store"), any());

        servicio.generarPdfRevision("rev-same-store");
        verify(revisionRepository, never()).save(any());
    }
}
