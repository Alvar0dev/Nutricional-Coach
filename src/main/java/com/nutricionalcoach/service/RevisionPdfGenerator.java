package com.nutricionalcoach.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.nutricionalcoach.model.MedicionBiometrica;
import com.nutricionalcoach.model.Paciente;
import com.nutricionalcoach.model.Revision;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Generador de informes PDF de revisión mensual basado en OpenPDF ({@link PdfPTable}).
 * Produce un documento estructurado con cabecera, ficha del paciente, comparativa biométrica
 * y bloques de ajustes de dieta, entrenamiento y comentarios, aplicando {@code "-"} como fallback.
 */
@Component
public class RevisionPdfGenerator {

    private static final String FALLBACK = "-";
    private static final Color COLOR_PRIMARIO = new Color(15, 118, 110);
    private static final Color COLOR_FONDO_ALTERNO = new Color(241, 245, 249);
    private static final Color COLOR_BORDE = new Color(203, 213, 225);
    private static final Color COLOR_TEXTO = new Color(30, 41, 59);
    private static final Color COLOR_SUBTEXTO = new Color(71, 85, 105);

    private static final Font FONT_TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, COLOR_PRIMARIO);
    private static final Font FONT_SUBTITULO = FontFactory.getFont(FontFactory.HELVETICA, 10, COLOR_SUBTEXTO);
    private static final Font FONT_SECCION = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_PRIMARIO);
    private static final Font FONT_CABECERA_TABLA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
    private static final Font FONT_ETIQUETA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, COLOR_TEXTO);
    private static final Font FONT_VALOR = FontFactory.getFont(FontFactory.HELVETICA, 10, COLOR_TEXTO);

    /**
     * Genera los bytes de un PDF de revisión mensual con información opcional de paciente y mediciones.
     *
     * @param revision         entidad de revisión (obligatoria)
     * @param paciente         datos del paciente asociados (opcional)
     * @param medicionAnterior medición previa comparada (opcional)
     * @param medicionActual   medición actual comparada (opcional)
     * @return contenido binario del PDF generado
     */
    public byte[] generate(Revision revision, Paciente paciente,
                           MedicionBiometrica medicionAnterior, MedicionBiometrica medicionActual) {
        if (revision == null) {
            throw new IllegalArgumentException("La revisión es obligatoria para generar el PDF");
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, baos);
            document.open();

            addTitleHeader(document, revision);
            addPatientSection(document, revision, paciente);
            addBiometricTable(document, revision, medicionAnterior, medicionActual);
            addPlanSection(document, revision);

            document.close();
        } catch (Exception ex) {
            throw new IllegalStateException("Error generando PDF enriquecido de la revisión", ex);
        }
        return baos.toByteArray();
    }

    private void addTitleHeader(Document document, Revision revision) throws DocumentException {
        Paragraph titulo = new Paragraph("Nutricional Coach - Informe de Revisión Mensual", FONT_TITULO);
        titulo.setSpacingAfter(4f);
        document.add(titulo);

        String fecha = formatDate(revision.getFechaRevision());
        String metaText = "Revisión: " + formatText(revision.getId()) + "  |  Fecha: " + fecha;
        Paragraph meta = new Paragraph(metaText, FONT_SUBTITULO);
        meta.setSpacingAfter(14f);
        document.add(meta);
    }

    private void addPatientSection(Document document, Revision revision, Paciente paciente) throws DocumentException {
        addSectionTitle(document, "Datos del paciente");

        PdfPTable table = new PdfPTable(new float[]{1.4f, 3.6f});
        table.setWidthPercentage(100f);
        table.setSpacingAfter(14f);

        String nombreCompleto = (paciente != null)
                ? joinNonBlank(paciente.getNombre(), paciente.getApellidos())
                : FALLBACK;
        String email = (paciente != null) ? formatText(paciente.getEmail()) : FALLBACK;
        String telefono = (paciente != null) ? formatText(paciente.getTelefono()) : FALLBACK;
        String objetivo = (paciente != null) ? formatText(paciente.getObjetivo()) : FALLBACK;

        addKeyValueRow(table, "Nombre completo", nombreCompleto, false);
        addKeyValueRow(table, "ID paciente", formatText(revision.getPacienteId()), true);
        addKeyValueRow(table, "Email", email, false);
        addKeyValueRow(table, "Teléfono", telefono, true);
        addKeyValueRow(table, "Objetivo", objetivo, false);

        document.add(table);
    }

    private void addBiometricTable(Document document, Revision revision,
                                   MedicionBiometrica anterior, MedicionBiometrica actual) throws DocumentException {
        addSectionTitle(document, "Comparativa biométrica y deltas");

        PdfPTable table = new PdfPTable(new float[]{2.2f, 1.6f, 1.6f, 1.4f});
        table.setWidthPercentage(100f);
        table.setSpacingAfter(14f);

        String colAnterior = "Anterior (" + ((anterior != null) ? formatDate(anterior.getFecha()) : FALLBACK) + ")";
        String colActual = "Actual (" + ((actual != null) ? formatDate(actual.getFecha()) : FALLBACK) + ")";

        table.addCell(createHeaderCell("Métrica", Element.ALIGN_LEFT));
        table.addCell(createHeaderCell(colAnterior, Element.ALIGN_RIGHT));
        table.addCell(createHeaderCell(colActual, Element.ALIGN_RIGHT));
        table.addCell(createHeaderCell("Delta", Element.ALIGN_RIGHT));
        table.setHeaderRows(1);

        addMetricRow(table, "Peso (kg)",
                anterior != null ? anterior.getPesoKg() : null,
                actual != null ? actual.getPesoKg() : null,
                revision.getDeltaPeso(), false);
        addMetricRow(table, "Grasa corporal (%)",
                anterior != null ? anterior.getGrasaPct() : null,
                actual != null ? actual.getGrasaPct() : null,
                revision.getDeltaGrasa(), true);
        addMetricRow(table, "Masa muscular (kg)",
                anterior != null ? anterior.getMasaMuscularKg() : null,
                actual != null ? actual.getMasaMuscularKg() : null,
                revision.getDeltaMusculo(), false);
        addMetricRow(table, "Cintura (cm)",
                anterior != null ? anterior.getCinturaCm() : null,
                actual != null ? actual.getCinturaCm() : null,
                computeDifference(anterior != null ? anterior.getCinturaCm() : null,
                        actual != null ? actual.getCinturaCm() : null),
                true);

        document.add(table);
    }

    private void addPlanSection(Document document, Revision revision) throws DocumentException {
        addSectionTitle(document, "Plan nutricional, entrenamiento y comentarios");

        PdfPTable table = new PdfPTable(new float[]{1.5f, 3.5f});
        table.setWidthPercentage(100f);

        addKeyValueRow(table, "Ajustes de dieta", formatText(revision.getAjustesDieta()), false);
        addKeyValueRow(table, "Ajustes de entrenamiento", formatText(revision.getAjustesEntreno()), true);
        addKeyValueRow(table, "Comentarios", formatText(revision.getComentariosAjuste()), false);

        document.add(table);
    }

    private void addSectionTitle(Document document, String text) throws DocumentException {
        Paragraph heading = new Paragraph(text, FONT_SECCION);
        heading.setSpacingBefore(2f);
        heading.setSpacingAfter(6f);
        document.add(heading);
    }

    private void addKeyValueRow(PdfPTable table, String label, String value, boolean shaded) {
        table.addCell(createBodyCell(label, FONT_ETIQUETA, Element.ALIGN_LEFT, shaded));
        table.addCell(createBodyCell(value, FONT_VALOR, Element.ALIGN_LEFT, shaded));
    }

    private void addMetricRow(PdfPTable table, String label, Double anteriorVal,
                              Double actualVal, Double deltaVal, boolean shaded) {
        table.addCell(createBodyCell(label, FONT_ETIQUETA, Element.ALIGN_LEFT, shaded));
        table.addCell(createBodyCell(formatNumber(anteriorVal), FONT_VALOR, Element.ALIGN_RIGHT, shaded));
        table.addCell(createBodyCell(formatNumber(actualVal), FONT_VALOR, Element.ALIGN_RIGHT, shaded));
        table.addCell(createBodyCell(formatSignedDelta(deltaVal), FONT_VALOR, Element.ALIGN_RIGHT, shaded));
    }

    private PdfPCell createHeaderCell(String text, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FONT_CABECERA_TABLA));
        cell.setBackgroundColor(COLOR_PRIMARIO);
        cell.setBorderColor(COLOR_PRIMARIO);
        cell.setHorizontalAlignment(align);
        cell.setPadding(6f);
        return cell;
    }

    private PdfPCell createBodyCell(String text, Font font, int align, boolean shaded) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        if (shaded) {
            cell.setBackgroundColor(COLOR_FONDO_ALTERNO);
        }
        cell.setBorderColor(COLOR_BORDE);
        cell.setHorizontalAlignment(align);
        cell.setPadding(6f);
        return cell;
    }

    private String formatText(String value) {
        return (value == null || value.isBlank()) ? FALLBACK : value.trim();
    }

    private String formatDate(LocalDate date) {
        return (date == null) ? FALLBACK : date.toString();
    }

    private String joinNonBlank(String first, String second) {
        String f = (first == null) ? "" : first.trim();
        String s = (second == null) ? "" : second.trim();
        if (f.isEmpty() && s.isEmpty()) {
            return FALLBACK;
        }
        if (f.isEmpty()) {
            return s;
        }
        if (s.isEmpty()) {
            return f;
        }
        return f + " " + s;
    }

    private String formatNumber(Double value) {
        return (value == null) ? FALLBACK : String.format(Locale.US, "%.2f", value);
    }

    private String formatSignedDelta(Double value) {
        if (value == null) {
            return FALLBACK;
        }
        String formatted = String.format(Locale.US, "%.2f", value);
        return (value > 0) ? "+" + formatted : formatted;
    }

    private Double computeDifference(Double anterior, Double actual) {
        return (anterior != null && actual != null) ? (actual - anterior) : null;
    }
}
