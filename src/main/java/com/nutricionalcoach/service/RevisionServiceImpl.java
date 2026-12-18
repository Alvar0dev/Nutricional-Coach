package com.nutricionalcoach.service;

import com.nutricionalcoach.dto.RevisionDTO;
import com.nutricionalcoach.model.MedicionBiometrica;
import com.nutricionalcoach.model.Paciente;
import com.nutricionalcoach.model.Revision;
import com.nutricionalcoach.repository.MedicionBiometricaRepository;
import com.nutricionalcoach.repository.PacienteRepository;
import com.nutricionalcoach.repository.RevisionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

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
    private final PacienteRepository pacienteRepository;
    private final RevisionPdfGenerator revisionPdfGenerator;

    public RevisionServiceImpl(RevisionRepository revisionRepository) {
        this(revisionRepository, new LocalPdfStorageService(), null, null, null, new RevisionPdfGenerator());
    }

    public RevisionServiceImpl(RevisionRepository revisionRepository, PdfStorageService pdfStorageService) {
        this(revisionRepository, pdfStorageService, null, null, null, new RevisionPdfGenerator());
    }

    public RevisionServiceImpl(
            RevisionRepository revisionRepository,
            PdfStorageService pdfStorageService,
            MedicionBiometricaRepository medicionBiometricaRepository,
            RecordatorioService recordatorioService) {
        this(revisionRepository, pdfStorageService, medicionBiometricaRepository, recordatorioService,
                null, new RevisionPdfGenerator());
    }

    @Autowired
    public RevisionServiceImpl(
            RevisionRepository revisionRepository,
            PdfStorageService pdfStorageService,
            MedicionBiometricaRepository medicionBiometricaRepository,
            RecordatorioService recordatorioService,
            PacienteRepository pacienteRepository,
            RevisionPdfGenerator revisionPdfGenerator) {
        this.revisionRepository = revisionRepository;
        this.pdfStorageService = (pdfStorageService != null) ? pdfStorageService : new LocalPdfStorageService();
        this.medicionBiometricaRepository = medicionBiometricaRepository;
        this.recordatorioService = recordatorioService;
        this.pacienteRepository = pacienteRepository;
        this.revisionPdfGenerator = (revisionPdfGenerator != null)
                ? revisionPdfGenerator
                : new RevisionPdfGenerator();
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
    @Transactional
    public byte[] generarPdfRevision(String id) {
        Revision revision = revisionRepository.findById(id).orElse(null);
        if (revision == null) {
            return null;
        }

        Optional<byte[]> cached = pdfStorageService.loadPdf(id);
        if (cached.isPresent()) {
            return cached.get();
        }

        Paciente paciente = resolvePaciente(revision.getPacienteId());
        MedicionBiometrica anterior = resolveMedicion(revision.getMedicionAnteriorId());
        MedicionBiometrica actual = resolveMedicion(revision.getMedicionActualId());

        byte[] pdfBytes = revisionPdfGenerator.generate(revision, paciente, anterior, actual);
        String pdfUrl = pdfStorageService.storePdf(id, pdfBytes);
        if (pdfUrl != null && !pdfUrl.isBlank() && !Objects.equals(revision.getPdfUrl(), pdfUrl)) {
            revision.setPdfUrl(pdfUrl);
            revisionRepository.save(revision);
        }
        return pdfBytes;
    }

    private Paciente resolvePaciente(String pacienteId) {
        if (pacienteRepository == null || pacienteId == null || pacienteId.isBlank()) {
            return null;
        }
        return pacienteRepository.findById(pacienteId).orElse(null);
    }

    private MedicionBiometrica resolveMedicion(String medicionId) {
        if (medicionBiometricaRepository == null || medicionId == null || medicionId.isBlank()) {
            return null;
        }
        return medicionBiometricaRepository.findById(medicionId).orElse(null);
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
