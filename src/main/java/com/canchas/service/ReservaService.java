package com.canchas.service;

import com.canchas.model.*;
import com.canchas.repository.ReservaRepository;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ReservaService {

    private final ReservaRepository repo;

    public ReservaService(ReservaRepository repo) {
        this.repo = repo;
    }

    public Optional<Usuario> login(String email, String password) {
        return repo.autenticar(email.trim(), password.trim());
    }

    public List<TipoCancha> obtenerTiposCancha() {
        return repo.listarTiposCancha();
    }

    public List<Cancha> obtenerCanchasDisponibles() {
        return repo.listarCanchasDisponibles();
    }

    public List<Reserva> obtenerReservasDeOrganizador(Long idUsuario) {
        return repo.listarReservasPorOrganizador(idUsuario);
    }

    public Reserva obtenerReserva(Long idReserva) {
        return repo.buscarReservaPorId(idReserva);
    }

    public List<ParticipanteCuota> obtenerCuotas(Long idReserva) {
        return repo.listarCuotasPorReserva(idReserva);
    }

    @Transactional
    public Long crearReservaConCuotas(Usuario organizador, Integer idCancha, LocalDate fecha,
                                      LocalTime horaInicio, LocalTime horaFin, String participantesTexto) {
        if (!horaFin.isAfter(horaInicio)) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio.");
        }

        Cancha cancha = repo.buscarCanchaPorId(idCancha);
        if (!"DISPONIBLE".equals(cancha.getEstado())) {
            throw new IllegalArgumentException("La cancha seleccionada no está disponible.");
        }

        if (repo.existeCruceHorario(idCancha, fecha, horaInicio, horaFin)) {
            throw new IllegalArgumentException("La cancha ya tiene una reserva en ese horario.");
        }

        TipoCancha tipo = repo.buscarTipoCanchaPorId(cancha.getIdTipoCancha());

        List<String> invitados = new ArrayList<>();
        if (participantesTexto != null && !participantesTexto.isBlank()) {
            for (String linea : participantesTexto.split("\\r?\\n")) {
                String nombre = linea.trim();
                if (!nombre.isEmpty()) {
                    invitados.add(nombre);
                }
            }
        }

        int totalParticipantes = 1 + invitados.size();
        if (totalParticipantes < tipo.getParticipantesMin() || totalParticipantes > tipo.getParticipantesMax()) {
            throw new IllegalArgumentException(
                "Para " + tipo.getNombre() + " se requieren entre " + tipo.getParticipantesMin() +
                " y " + tipo.getParticipantesMax() + " participantes (incluyendo al organizador). Registraste: " + totalParticipantes + "."
            );
        }

        long minutos = Duration.between(horaInicio, horaFin).toMinutes();
        BigDecimal horas = BigDecimal.valueOf(minutos).divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        BigDecimal montoTotal = tipo.getTarifaHora().multiply(horas).setScale(2, RoundingMode.HALF_UP);
        BigDecimal montoCuota = montoTotal.divide(BigDecimal.valueOf(totalParticipantes), 2, RoundingMode.HALF_UP);

        Long idReserva;
        try {
            idReserva = repo.insertarReserva(organizador.getIdUsuario(), idCancha, fecha, horaInicio, horaFin, montoTotal);
        } catch (DataAccessException ex) {
            throw new IllegalArgumentException(ex.getMostSpecificCause().getMessage());
        }

        repo.insertarCuota(idReserva, organizador.getIdUsuario(), organizador.getNombreCompleto(), true, montoCuota);
        for (String invitado : invitados) {
            repo.insertarCuota(idReserva, null, invitado, false, montoCuota);
        }

        return idReserva;
    }

    @Transactional
    public void pagarCuota(Long idReserva, Long idCuota, String medioPago, String numeroOperacion) {
        if (medioPago == null || medioPago.isBlank() || numeroOperacion == null || numeroOperacion.isBlank()) {
            throw new IllegalArgumentException("Debe ingresar el medio de pago y el número de operación.");
        }
        repo.registrarPagoCuota(idCuota, medioPago.trim(), numeroOperacion.trim());

        if (repo.contarCuotasPendientes(idReserva) == 0) {
            repo.confirmarReserva(idReserva);
        }
    }
}
