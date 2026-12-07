package com.canchas.repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.canchas.model.Cancha;
import com.canchas.model.ParticipanteCuota;
import com.canchas.model.Reserva;
import com.canchas.model.TipoCancha;
import com.canchas.model.Usuario;

@Repository
public class ReservaRepository {

    private final JdbcTemplate jdbc;

    public ReservaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Usuario> autenticar(String email, String password) {
        String sql = """
            SELECT u.id_usuario, u.codigo_institucional, u.nombres, u.apellidos, u.email, tu.nombre AS tipo_usuario
            FROM usuario u
            JOIN tipo_usuario tu ON tu.id_tipo_usuario = u.id_tipo_usuario
            WHERE u.email = ? AND u.password_hash = ? AND u.activo = TRUE
            """;
        List<Usuario> lista = jdbc.query(sql, (rs, rowNum) -> {
            Usuario u = new Usuario();
            u.setIdUsuario(rs.getLong("id_usuario"));
            u.setCodigoInstitucional(rs.getString("codigo_institucional"));
            u.setNombres(rs.getString("nombres"));
            u.setApellidos(rs.getString("apellidos"));
            u.setEmail(rs.getString("email"));
            u.setTipoUsuario(rs.getString("tipo_usuario"));
            return u;
        }, email, password);
        return lista.stream().findFirst();
    }

    public List<TipoCancha> listarTiposCancha() {
        String sql = """
            SELECT id_tipo_cancha, nombre, descripcion, tarifa_hora, participantes_min, participantes_max
            FROM tipo_cancha
            ORDER BY id_tipo_cancha
            """;
        return jdbc.query(sql, (rs, rowNum) -> {
            TipoCancha tc = new TipoCancha();
            tc.setIdTipoCancha(rs.getShort("id_tipo_cancha"));
            tc.setNombre(rs.getString("nombre"));
            tc.setDescripcion(rs.getString("descripcion"));
            tc.setTarifaHora(rs.getBigDecimal("tarifa_hora"));
            tc.setParticipantesMin(rs.getShort("participantes_min"));
            tc.setParticipantesMax(rs.getShort("participantes_max"));
            return tc;
        });
    }

    public TipoCancha buscarTipoCanchaPorId(Short idTipoCancha) {
        String sql = """
            SELECT id_tipo_cancha, nombre, descripcion, tarifa_hora, participantes_min, participantes_max
            FROM tipo_cancha
            WHERE id_tipo_cancha = ?
            """;
        return jdbc.queryForObject(sql, (rs, rowNum) -> {
            TipoCancha tc = new TipoCancha();
            tc.setIdTipoCancha(rs.getShort("id_tipo_cancha"));
            tc.setNombre(rs.getString("nombre"));
            tc.setDescripcion(rs.getString("descripcion"));
            tc.setTarifaHora(rs.getBigDecimal("tarifa_hora"));
            tc.setParticipantesMin(rs.getShort("participantes_min"));
            tc.setParticipantesMax(rs.getShort("participantes_max"));
            return tc;
        }, idTipoCancha);
    }

    public List<Cancha> listarCanchasDisponibles() {
        String sql = """
            SELECT c.id_cancha, c.id_tipo_cancha, c.nombre, c.ubicacion, c.estado, tc.nombre AS tipo_nombre
            FROM cancha c
            JOIN tipo_cancha tc ON tc.id_tipo_cancha = c.id_tipo_cancha
            WHERE c.estado = 'DISPONIBLE'
            ORDER BY tc.id_tipo_cancha, c.nombre
            """;
        return jdbc.query(sql, (rs, rowNum) -> {
            Cancha c = new Cancha();
            c.setIdCancha(rs.getInt("id_cancha"));
            c.setIdTipoCancha(rs.getShort("id_tipo_cancha"));
            c.setNombre(rs.getString("nombre"));
            c.setUbicacion(rs.getString("ubicacion"));
            c.setEstado(rs.getString("estado"));
            c.setTipoNombre(rs.getString("tipo_nombre"));
            return c;
        });
    }

    public Cancha buscarCanchaPorId(Integer idCancha) {
        String sql = """
            SELECT c.id_cancha, c.id_tipo_cancha, c.nombre, c.ubicacion, c.estado, tc.nombre AS tipo_nombre
            FROM cancha c
            JOIN tipo_cancha tc ON tc.id_tipo_cancha = c.id_tipo_cancha
            WHERE c.id_cancha = ?
            """;
        return jdbc.queryForObject(sql, (rs, rowNum) -> {
            Cancha c = new Cancha();
            c.setIdCancha(rs.getInt("id_cancha"));
            c.setIdTipoCancha(rs.getShort("id_tipo_cancha"));
            c.setNombre(rs.getString("nombre"));
            c.setUbicacion(rs.getString("ubicacion"));
            c.setEstado(rs.getString("estado"));
            c.setTipoNombre(rs.getString("tipo_nombre"));
            return c;
        }, idCancha);
    }

    public boolean existeCruceHorario(Integer idCancha, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        String sql = """
            SELECT COUNT(*)
            FROM reserva
            WHERE id_cancha = ?
              AND fecha = ?
              AND estado IN ('PENDIENTE', 'CONFIRMADA')
              AND hora_inicio < ?
              AND hora_fin > ?
            """;
        Integer count = jdbc.queryForObject(sql, Integer.class, idCancha, fecha, fin, inicio);
        return count != null && count > 0;
    }

    public Long insertarReserva(Long idUsuario, Integer idCancha, LocalDate fecha, LocalTime inicio, LocalTime fin, BigDecimal montoTotal) {
        String sql = """
            INSERT INTO reserva (id_usuario, id_cancha, fecha, hora_inicio, hora_fin, monto_total, estado)
            VALUES (?, ?, ?, ?, ?, ?, 'PENDIENTE')
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, new String[]{"id_reserva"});
            ps.setLong(1, idUsuario);
            ps.setInt(2, idCancha);
            ps.setObject(3, fecha);
            ps.setObject(4, inicio);
            ps.setObject(5, fin);
            ps.setBigDecimal(6, montoTotal);
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public void insertarCuota(Long idReserva, Long idUsuario, String nombreParticipante, boolean esOrganizador, BigDecimal montoCuota) {
        String sql = """
            INSERT INTO participante_cuota (id_reserva, id_usuario, nombre_participante, es_organizador, monto_cuota, estado_pago)
            VALUES (?, ?, ?, ?, ?, 'PENDIENTE')
            """;
        jdbc.update(sql, idReserva, idUsuario, nombreParticipante, esOrganizador, montoCuota);
    }

    public List<Reserva> listarReservasPorOrganizador(Long idUsuario) {
        String sql = """
            SELECT r.id_reserva, r.id_usuario, r.id_cancha, c.nombre AS cancha_nombre, tc.nombre AS deporte_nombre,
                   u.nombres || ' ' || u.apellidos AS organizador_nombre,
                   r.fecha, r.hora_inicio, r.hora_fin, r.monto_total, r.estado
            FROM reserva r
            JOIN cancha c ON c.id_cancha = r.id_cancha
            JOIN tipo_cancha tc ON tc.id_tipo_cancha = c.id_tipo_cancha
            JOIN usuario u ON u.id_usuario = r.id_usuario
            WHERE r.id_usuario = ?
            ORDER BY r.fecha DESC, r.hora_inicio DESC
            """;
        return jdbc.query(sql, (rs, rowNum) -> mapReserva(rs), idUsuario);
    }

    public Reserva buscarReservaPorId(Long idReserva) {
        String sql = """
            SELECT r.id_reserva, r.id_usuario, r.id_cancha, c.nombre AS cancha_nombre, tc.nombre AS deporte_nombre,
                   u.nombres || ' ' || u.apellidos AS organizador_nombre,
                   r.fecha, r.hora_inicio, r.hora_fin, r.monto_total, r.estado
            FROM reserva r
            JOIN cancha c ON c.id_cancha = r.id_cancha
            JOIN tipo_cancha tc ON tc.id_tipo_cancha = c.id_tipo_cancha
            JOIN usuario u ON u.id_usuario = r.id_usuario
            WHERE r.id_reserva = ?
            """;
        return jdbc.queryForObject(sql, (rs, rowNum) -> mapReserva(rs), idReserva);
    }

    private Reserva mapReserva(java.sql.ResultSet rs) throws java.sql.SQLException {
        Reserva r = new Reserva();
        r.setIdReserva(rs.getLong("id_reserva"));
        r.setIdUsuario(rs.getLong("id_usuario"));
        r.setIdCancha(rs.getInt("id_cancha"));
        r.setCanchaNombre(rs.getString("cancha_nombre"));
        r.setDeporteNombre(rs.getString("deporte_nombre"));
        r.setOrganizadorNombre(rs.getString("organizador_nombre"));
        r.setFecha(rs.getObject("fecha", LocalDate.class));
        r.setHoraInicio(rs.getObject("hora_inicio", LocalTime.class));
        r.setHoraFin(rs.getObject("hora_fin", LocalTime.class));
        r.setMontoTotal(rs.getBigDecimal("monto_total"));
        r.setEstado(rs.getString("estado"));
        return r;
    }

    public List<ParticipanteCuota> listarCuotasPorReserva(Long idReserva) {
        String sql = """
            SELECT id_participante_cuota, id_reserva, nombre_participante, es_organizador,
                   monto_cuota, estado_pago, fecha_pago, medio_pago, numero_operacion
            FROM participante_cuota
            WHERE id_reserva = ?
            ORDER BY es_organizador DESC, id_participante_cuota ASC
            """;
        return jdbc.query(sql, (rs, rowNum) -> {
            ParticipanteCuota pc = new ParticipanteCuota();
            pc.setIdParticipanteCuota(rs.getLong("id_participante_cuota"));
            pc.setIdReserva(rs.getLong("id_reserva"));
            pc.setNombreParticipante(rs.getString("nombre_participante"));
            pc.setEsOrganizador(rs.getBoolean("es_organizador"));
            pc.setMontoCuota(rs.getBigDecimal("monto_cuota"));
            pc.setEstadoPago(rs.getString("estado_pago"));
            pc.setFechaPago(rs.getObject("fecha_pago", LocalDateTime.class));
            pc.setMedioPago(rs.getString("medio_pago"));
            pc.setNumeroOperacion(rs.getString("numero_operacion"));
            return pc;
        }, idReserva);
    }

    public void registrarPagoCuota(Long idCuota, String medioPago, String numeroOperacion) {
        String sql = """
            UPDATE participante_cuota
            SET estado_pago = 'PAGADA',
                fecha_pago = CURRENT_TIMESTAMP,
                medio_pago = ?,
                numero_operacion = ?
            WHERE id_participante_cuota = ?
            """;
        jdbc.update(sql, medioPago, numeroOperacion, idCuota);
    }

    public int contarCuotasPendientes(Long idReserva) {
        String sql = "SELECT COUNT(*) FROM participante_cuota WHERE id_reserva = ? AND estado_pago = 'PENDIENTE'";
        Integer count = jdbc.queryForObject(sql, Integer.class, idReserva);
        return count != null ? count : 0;
    }

    public void confirmarReserva(Long idReserva) {
        jdbc.update("UPDATE reserva SET estado = 'CONFIRMADA' WHERE id_reserva = ?", idReserva);
    }
}