package com.canchas.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.canchas.model.ParticipanteCuota;
import com.canchas.model.Reserva;
import com.canchas.model.Usuario;
import com.canchas.service.ReservaService;

import jakarta.servlet.http.HttpSession;

@Controller
public class ReservaController {

    private final ReservaService service;

    public ReservaController(ReservaService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String inicio(HttpSession session) {
        if (session.getAttribute("usuario") != null) {
            return "redirect:/panel";
        }
        return "login";
    }

    @PostMapping("/login")
    public String procesarLogin(@RequestParam String email,
                                @RequestParam String password,
                                HttpSession session,
                                RedirectAttributes redirect) {
        Optional<Usuario> usuario = service.login(email, password);
        if (usuario.isPresent()) {
            session.setAttribute("usuario", usuario.get());
            return "redirect:/panel";
        }
        redirect.addFlashAttribute("error", "Correo o contraseña incorrectos.");
        return "redirect:/";
    }

    @GetMapping("/logout")
    public String cerrarSesion(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    @GetMapping("/panel")
    public String verPanel(HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) {
            return "redirect:/";
        }
        model.addAttribute("usuario", usuario);
        model.addAttribute("tiposCancha", service.obtenerTiposCancha());
        model.addAttribute("canchas", service.obtenerCanchasDisponibles());
        model.addAttribute("reservas", service.obtenerReservasDeOrganizador(usuario.getIdUsuario()));
        return "panel";
    }

    @PostMapping("/reservas/crear")
    public String crearReserva(@RequestParam Integer idCancha,
                               @RequestParam LocalDate fecha,
                               @RequestParam LocalTime horaInicio,
                               @RequestParam LocalTime horaFin,
                               @RequestParam(defaultValue = "") String participantes,
                               HttpSession session,
                               RedirectAttributes redirect) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) {
            return "redirect:/";
        }
        try {
            Long idReserva = service.crearReservaConCuotas(usuario, idCancha, fecha, horaInicio, horaFin, participantes);
            redirect.addFlashAttribute("exito", "Reserva creada en estado PENDIENTE y cuotas generadas.");
            return "redirect:/reservas/" + idReserva;
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/panel";
        }
    }

    @GetMapping("/reservas/{id}")
    public String verDetalleReserva(@PathVariable Long id, HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) {
            return "redirect:/";
        }
        Reserva reserva = service.obtenerReserva(id);
        List<ParticipanteCuota> cuotas = service.obtenerCuotas(id);

        BigDecimal recaudado = BigDecimal.ZERO;
        BigDecimal pendiente = BigDecimal.ZERO;
        long pagados = 0;

        for (ParticipanteCuota c : cuotas) {
            if ("PAGADA".equals(c.getEstadoPago())) {
                recaudado = recaudado.add(c.getMontoCuota());
                pagados++;
            } else {
                pendiente = pendiente.add(c.getMontoCuota());
            }
        }

        model.addAttribute("usuario", usuario);
        model.addAttribute("reserva", reserva);
        model.addAttribute("cuotas", cuotas);
        model.addAttribute("recaudado", recaudado);
        model.addAttribute("pendiente", pendiente);
        model.addAttribute("pagados", pagados);
        model.addAttribute("faltantes", cuotas.size() - pagados);
        return "detalle";
    }

    @PostMapping("/reservas/{idReserva}/pagar/{idCuota}")
    public String registrarPago(@PathVariable Long idReserva,
                                @PathVariable Long idCuota,
                                @RequestParam String medioPago,
                                @RequestParam String numeroOperacion,
                                HttpSession session,
                                RedirectAttributes redirect) {
        if (session.getAttribute("usuario") == null) {
            return "redirect:/";
        }
        try {
            service.pagarCuota(idReserva, idCuota, medioPago, numeroOperacion);
            redirect.addFlashAttribute("exito", "Pago registrado correctamente.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/reservas/" + idReserva;
    }
}
