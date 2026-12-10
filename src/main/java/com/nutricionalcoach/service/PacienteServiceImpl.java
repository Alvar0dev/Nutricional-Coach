package com.nutricionalcoach.service;

import com.nutricionalcoach.dto.PacienteDTO;
import com.nutricionalcoach.model.Paciente;
import com.nutricionalcoach.repository.PacienteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Implementación del servicio de pacientes con soft-delete obligatorio.
 * Toda eliminación marca activo=false y fechaBaja; nunca elimina físicamente.
 */
@Service
public class PacienteServiceImpl implements PacienteService {

    private final PacienteRepository pacienteRepository;
    private final RecordatorioService recordatorioService;

    public PacienteServiceImpl(PacienteRepository pacienteRepository) {
        this(pacienteRepository, null);
    }

    @Autowired
    public PacienteServiceImpl(PacienteRepository pacienteRepository, RecordatorioService recordatorioService) {
        this.pacienteRepository = pacienteRepository;
        this.recordatorioService = recordatorioService;
    }

    @Override
    @Transactional
    public boolean softDeletePaciente(String id) {
        Optional<Paciente> paciente = pacienteRepository.findById(id);
        if (paciente.isEmpty()) {
            return false;
        }
        Paciente p = paciente.get();
        p.softDelete();
        pacienteRepository.save(p);
        return true;
    }

    @Override
    @Transactional
    public PacienteDTO crearPaciente(PacienteDTO pacienteDTO) {
        validateRequiredFields(pacienteDTO);
        Paciente paciente = new Paciente(
                null,
                pacienteDTO.getNombre(),
                pacienteDTO.getApellidos(),
                pacienteDTO.getEmail(),
                pacienteDTO.getTelefono(),
                pacienteDTO.getObjetivo(),
                pacienteDTO.getFechaAlta());
        Paciente guardado = pacienteRepository.save(paciente);
        if (recordatorioService != null) {
            recordatorioService.programarSeguimientoMensual(guardado.getId(), guardado.getFechaAlta());
        }
        return toDto(guardado);
    }

    @Override
    @Transactional
    public Optional<PacienteDTO> actualizarPaciente(String id, PacienteDTO pacienteDTO) {
        validateRequiredFields(pacienteDTO);
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        Optional<Paciente> existente = pacienteRepository.findById(id);
        // Never allow updating or reactivating a soft-deleted patient.
        if (existente.isEmpty() || !Boolean.TRUE.equals(existente.get().getActivo())) {
            return Optional.empty();
        }
        Paciente paciente = existente.get();
        paciente.setNombre(pacienteDTO.getNombre());
        paciente.setApellidos(pacienteDTO.getApellidos());
        paciente.setEmail(pacienteDTO.getEmail());
        paciente.setTelefono(pacienteDTO.getTelefono());
        paciente.setObjetivo(pacienteDTO.getObjetivo());
        return Optional.of(toDto(pacienteRepository.save(paciente)));
    }

    private void validateRequiredFields(PacienteDTO pacienteDTO) {
        if (pacienteDTO == null) {
            throw new IllegalArgumentException("El paciente no puede ser nulo");
        }
        if (pacienteDTO.getNombre() == null || pacienteDTO.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (pacienteDTO.getEmail() == null || pacienteDTO.getEmail().isBlank()) {
            throw new IllegalArgumentException("El email es obligatorio");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PacienteDTO> obtenerPacientePorId(String id) {
        return pacienteRepository.findById(id)
                .map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PacienteDTO> listarPacientesActivos(int page, int size) {
        if (page < 1) {
            page = 1;
        }
        if (size < 1) {
            size = 20;
        }
        List<Paciente> activos = pacienteRepository.findByActivoTrue();
        int from = (page - 1) * size;
        int to = Math.min(from + size, activos.size());
        if (from > activos.size()) {
            from = activos.size();
        }
        return activos.subList(from, to).stream()
                .map(this::toDto)
                .toList();
    }

    private PacienteDTO toDto(Paciente paciente) {
        return new PacienteDTO(
                paciente.getId(),
                paciente.getNombre(),
                paciente.getApellidos(),
                paciente.getEmail(),
                paciente.getTelefono(),
                paciente.getObjetivo(),
                paciente.getFechaAlta());
    }
}
