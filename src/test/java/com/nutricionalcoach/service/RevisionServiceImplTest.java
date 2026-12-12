package com.nutricionalcoach.service;

import com.nutricionalcoach.dto.RevisionDTO;
import com.nutricionalcoach.model.MedicionBiometrica;
import com.nutricionalcoach.model.Revision;
import com.nutricionalcoach.repository.MedicionBiometricaRepository;
import com.nutricionalcoach.repository.RevisionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

    @Mock
    private MedicionBiometricaRepository medicionBiometricaRepository;

    @Mock
    private RecordatorioService recordatorioService;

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
}
