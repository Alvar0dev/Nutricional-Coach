package com.nutricionalcoach.service;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.nutricionalcoach.model.MedicionBiometrica;
import com.nutricionalcoach.model.Paciente;
import com.nutricionalcoach.model.Revision;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RevisionPdfGeneratorTest {

    private final RevisionPdfGenerator generator = new RevisionPdfGenerator();

    @Test
    void generar_conDatosCompletosDePacienteYMediciones_incluyeSeccionesYTablaComparativa() throws Exception {
        Paciente paciente = new Paciente(
                "pac-1",
                "Laura",
                "Martínez",
                "laura@nutricional.test",
                "600112233",
                "Recomposición corporal",
                LocalDate.of(2026, 10, 1)
        );
        MedicionBiometrica anterior = new MedicionBiometrica(
                "med-1", "pac-1", LocalDate.of(2026, 10, 15),
                75.4, 22.0, 52.1, 83.0
        );
        MedicionBiometrica actual = new MedicionBiometrica(
                "med-2", "pac-1", LocalDate.of(2026, 11, 15),
                73.2, 20.1, 53.0, 80.5
        );
        Revision revision = new Revision(
                "rev-101", "pac-1", "med-1", "med-2",
                -2.2, -1.9, 0.9,
                "Excelente progreso en adherencia.",
                "Subir proteína a 135g/día",
                "4 días fuerza + 2 sesiones zona 2",
                null,
                LocalDate.of(2026, 11, 16)
        );

        byte[] pdfBytes = generator.generate(revision, paciente, anterior, actual);

        assertThat(pdfBytes).isNotNull();
        assertThat(new String(pdfBytes, 0, 4)).isEqualTo("%PDF");

        try (PdfReader reader = new PdfReader(pdfBytes)) {
            assertThat(reader.getNumberOfPages()).isGreaterThanOrEqualTo(1);
            String texto = new PdfTextExtractor(reader).getTextFromPage(1);

            assertThat(texto).contains("Nutricional Coach");
            assertThat(texto).contains("rev-101");
            assertThat(texto).contains("2026-11-16");
            assertThat(texto).contains("Laura Martínez");
            assertThat(texto).contains("laura@nutricional.test");
            assertThat(texto).contains("600112233");
            assertThat(texto).contains("Recomposición corporal");

            assertThat(texto).contains("75.40");
            assertThat(texto).contains("73.20");
            assertThat(texto).contains("-2.20");
            assertThat(texto).contains("22.00");
            assertThat(texto).contains("20.10");
            assertThat(texto).contains("-1.90");
            assertThat(texto).contains("52.10");
            assertThat(texto).contains("53.00");
            assertThat(texto).contains("+0.90");
            assertThat(texto).contains("83.00");
            assertThat(texto).contains("80.50");

            assertThat(texto).contains("Subir proteína a 135g/día");
            assertThat(texto).contains("4 días fuerza + 2 sesiones zona 2");
            assertThat(texto).contains("Excelente progreso en adherencia.");
        }
    }

    @Test
    void generar_sinPacienteNiMediciones_aplicaFallbackLimpioSinExcepcion() throws Exception {
        Revision revision = new Revision();
        revision.setId("rev-fallback");
        revision.setPacienteId("pac-missing");

        byte[] pdfBytes = generator.generate(revision, null, null, null);

        assertThat(pdfBytes).isNotNull();
        assertThat(new String(pdfBytes, 0, 4)).isEqualTo("%PDF");

        try (PdfReader reader = new PdfReader(pdfBytes)) {
            assertThat(reader.getNumberOfPages()).isGreaterThanOrEqualTo(1);
            String texto = new PdfTextExtractor(reader).getTextFromPage(1);

            assertThat(texto).contains("rev-fallback");
            assertThat(texto).contains("pac-missing");
            assertThat(texto).contains("-");
        }
    }

    @Test
    void generar_revisionNula_lanzaIllegalArgumentException() {
        assertThatThrownBy(() -> generator.generate(null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
