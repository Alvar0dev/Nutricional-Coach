package com.nutricionalcoach.service;

import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.nutricionalcoach.dto.RevisionDTO;
import com.nutricionalcoach.model.MedicionBiometrica;
import com.nutricionalcoach.model.Revision;
import com.nutricionalcoach.repository.MedicionBiometricaRepository;
import com.nutricionalcoach.repository.RevisionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import java.io.ByteArrayOutputStream;

/**
 * Implementación del servicio de revisiones mensuales.
 * Calcula deltas entre mediciones anteriores y actuales, programa el seguimiento
 * mensual automático y registra ajustes de dieta y entreno.
 */
@Service
public class RevisionServiceImpl implements RevisionService {

    private final RevisionRepository revisionRepository;
    private final PdfStorageService pdfStorageService;
    private final MedicionBiometricaRepository medicionBiometricaRepository;
    private final RecordatorioService recordatorioService;

    public RevisionServiceImpl(RevisionRepository revisionRepository) {
        this(revisionRepository, new LocalPdfStorageService(), null, null);
    }

    public RevisionServiceImpl(RevisionRepository revisionRepository, PdfStorageService pdfStorageService) {
        this(revisionRepository, pdfStorageService, null, null);
    }

    @Autowired
    public RevisionServiceImpl(
            RevisionRepository revisionRepository,
            PdfStorageService pdfStorageService,
            MedicionBiometricaRepository medicionBiometricaRepository,
            RecordatorioService recordatorioService) {
        this.revisionRepository = revisionRepository;
        this.pdfStorageService = (pdfStorageService != null) ? pdfStorageService : new LocalPdfStorageService();
        this.medicionBiometricaRepository = medicionBiometricaRepository;
        this.recordatorioService = recordatorioService;
    }

    @Override
    @Transactional
    public RevisionDTO crearRevision(RevisionDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("La revisión no puede ser nula");
        }
        if (dto.getPacienteId() == null || dto.getPacienteId().isBlank()) {
            throw new IllegalArgumentException("El paciente es obligatorio");
        }

        Revision revision = new Revision();
        revision.setPacienteId(dto.getPacienteId());
        revision.setMedicionAnteriorId(dto.getMedicionAnteriorId());
        revision.setMedicionActualId(dto.getMedicionActualId());
        resolveAndPopulateDeltas(dto, revision);
        revision.setComentariosAjuste(dto.getComentariosAjuste());
        revision.setAjustesDieta(dto.getAjustesDieta());
        revision.setAjustesEntreno(dto.getAjustesEntreno());
        revision.setPdfUrl(dto.getPdfUrl());
        revision.setFechaRevision(dto.getFechaRevision() != null ? dto.getFechaRevision() : LocalDate.now());

        Revision guardada = revisionRepository.save(revision);
        if (recordatorioService != null) {
            recordatorioService.programarSeguimientoMensual(guardada.getPacienteId(), guardada.getFechaRevision());
        }
        return toDto(guardada);
    }

    private void resolveAndPopulateDeltas(RevisionDTO dto, Revision revision) {
        boolean hasAnterior = dto.getMedicionAnteriorId() != null && !dto.getMedicionAnteriorId().isBlank();
        boolean hasActual = dto.getMedicionActualId() != null && !dto.getMedicionActualId().isBlank();

        if (hasAnterior != hasActual) {
            throw new IllegalArgumentException("Debe indicar tanto la medición anterior como la actual");
        }

        if (hasAnterior && medicionBiometricaRepository != null) {
            MedicionBiometrica anterior = medicionBiometricaRepository.findById(dto.getMedicionAnteriorId())
                    .orElseThrow(() -> new IllegalArgumentException("La medición anterior no existe"));
            MedicionBiometrica actual = medicionBiometricaRepository.findById(dto.getMedicionActualId())
                    .orElseThrow(() -> new IllegalArgumentException("La medición actual no existe"));

            if (!dto.getPacienteId().equals(anterior.getPacienteId())
                    || !dto.getPacienteId().equals(actual.getPacienteId())) {
                throw new IllegalArgumentException("Las mediciones no pertenecen al paciente indicado");
            }

            revision.setDeltaPeso(computeDelta(anterior.getPesoKg(), actual.getPesoKg(), dto.getDeltaPeso(), false));
            revision.setDeltaGrasa(computeDelta(anterior.getGrasaPct(), actual.getGrasaPct(), dto.getDeltaGrasa(), false));
            revision.setDeltaMusculo(computeDelta(anterior.getMasaMuscularKg(), actual.getMasaMuscularKg(), dto.getDeltaMusculo(), true));
            return;
        }

        revision.setDeltaPeso(dto.getDeltaPeso());
        revision.setDeltaGrasa(dto.getDeltaGrasa());
        revision.setDeltaMusculo(dto.getDeltaMusculo());
    }

    private Double computeDelta(Double anteriorVal, Double actualVal, Double fallback, boolean allowSingleNullAsZero) {
        if (anteriorVal != null && actualVal != null) {
            return roundTwoDecimals(actualVal - anteriorVal);
        }
        if (allowSingleNullAsZero && (anteriorVal != null || actualVal != null)) {
            double ant = (anteriorVal != null) ? anteriorVal : 0.0;
            double act = (actualVal != null) ? actualVal : 0.0;
            return roundTwoDecimals(act - ant);
        }
        return fallback;
    }

    private Double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RevisionDTO> listarRevisiones() {
        return revisionRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public RevisionDTO obtenerRevisionPorId(String id) {
        return revisionRepository.findById(id)
                .map(this::toDto)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generarPdfRevision(String id) {
        Revision revision = revisionRepository.findById(id).orElse(null);
        if (revision == null) {
            return null;
        }

        Optional<byte[]> cached = pdfStorageService.loadPdf(id);
        if (cached.isPresent()) {
            return cached.get();
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            Document document = new Document();
            PdfWriter.getInstance(document, baos);
            document.open();
            document.add(new Paragraph("Nutricional Coach - Revisión Mensual"));
            document.add(new Paragraph("ID de revisión: " + revision.getId()));
            document.add(new Paragraph("ID de paciente: " + revision.getPacienteId()));
            document.add(new Paragraph("Fecha: " + revision.getFechaRevision()));
            document.add(new Paragraph("Deltas calculados:"));
            document.add(new Paragraph("  Peso: " + revision.getDeltaPeso() + " kg"));
            document.add(new Paragraph("  Grasa: " + revision.getDeltaGrasa() + " %"));
            document.add(new Paragraph("  Músculo: " + revision.getDeltaMusculo() + " kg"));
            document.add(new Paragraph("Ajustes de dieta: " + revision.getAjustesDieta()));
            document.add(new Paragraph("Ajustes de entreno: " + revision.getAjustesEntreno()));
            document.add(new Paragraph("Comentarios: " + revision.getComentariosAjuste()));
            document.close();
        } catch (Exception e) {
            throw new IllegalStateException("Error generando PDF de la revisión", e);
        }
        byte[] pdfBytes = baos.toByteArray();
        String pdfUrl = pdfStorageService.storePdf(id, pdfBytes);
        if (revision.getPdfUrl() == null || revision.getPdfUrl().isBlank()) {
            revision.setPdfUrl(pdfUrl);
        }
        return pdfBytes;
    }

    private RevisionDTO toDto(Revision revision) {
        return new RevisionDTO(
                revision.getId(),
                revision.getPacienteId(),
                revision.getMedicionAnteriorId(),
                revision.getMedicionActualId(),
                revision.getDeltaPeso(),
                revision.getDeltaGrasa(),
                revision.getDeltaMusculo(),
                revision.getComentariosAjuste(),
                revision.getAjustesDieta(),
                revision.getAjustesEntreno(),
                revision.getPdfUrl(),
                revision.getFechaRevision());
    }
}
