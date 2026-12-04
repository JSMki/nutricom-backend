package com.example.nutricom.repositories;

import com.example.nutricom.dto.CreateRequestRequest;
import com.example.nutricom.dto.RequestFoodItem;
import com.example.nutricom.models.Request;
import com.example.nutricom.models.RequestFood;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class RequestRepository {

    private static final String SELECT = """
            SELECT s.id_solicitud, s.id_beneficiario,
                   trim(concat_ws(' ', b.nombre, b.apellido, b.apellido_materno)) AS nombre_beneficiario,
                   s.fecha_solicitud, s.motivo, s.numero_integrantes, s.prioridad,
                   s.estado, s.id_organizacion, e.id_entrega
            FROM solicitudes s
            JOIN v_beneficiarios b USING (id_beneficiario)
            LEFT JOIN entregas e ON e.id_solicitud = s.id_solicitud
            """;

    private static final RowMapper<Request> MAPPER = (rs, row) -> new Request(
            rs.getInt("id_solicitud"),
            rs.getInt("id_beneficiario"),
            rs.getString("nombre_beneficiario"),
            rs.getObject("fecha_solicitud", LocalDate.class),
            rs.getString("motivo"),
            rs.getObject("numero_integrantes", Integer.class),
            rs.getString("prioridad"),
            rs.getString("estado"),
            rs.getObject("id_organizacion", Integer.class),
            rs.getObject("id_entrega", Integer.class),
            List.of());

    private final JdbcTemplate jdbc;

    public RequestRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Request> listarPendientes() {
        return agregarAlimentos(jdbc.query(SELECT
                + " WHERE s.estado = 'pendiente' AND s.id_organizacion IS NULL"
                + " ORDER BY s.fecha_solicitud, s.id_solicitud", MAPPER));
    }

    public List<Request> listarAtendidas() {
        return agregarAlimentos(jdbc.query(SELECT
                + " WHERE s.estado <> 'pendiente' ORDER BY s.fecha_solicitud, s.id_solicitud", MAPPER));
    }

    public List<Request> listarPorBeneficiario(int idBeneficiario) {
        return agregarAlimentos(jdbc.query(SELECT
                + " WHERE s.id_beneficiario = ? ORDER BY s.fecha_solicitud DESC, s.id_solicitud DESC",
                MAPPER, idBeneficiario));
    }

    public List<Request> listarAtendidasPorOrganizacion(int idOrganizacion) {
        return agregarAlimentos(jdbc.query(SELECT
                + " WHERE s.id_organizacion = ? ORDER BY s.fecha_solicitud DESC, s.id_solicitud DESC",
                MAPPER, idOrganizacion));
    }

    public Optional<Request> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE s.id_solicitud = ?", MAPPER, id)
                .stream().findFirst().map(this::agregarAlimentos);
    }

    public Request crear(int idBeneficiario, int numeroIntegrantes, CreateRequestRequest datos) {
        Integer id = jdbc.queryForObject("""
                INSERT INTO solicitudes
                    (id_beneficiario, fecha_solicitud, motivo, numero_integrantes, prioridad, estado)
                VALUES (?, ?, ?, ?, ?, 'pendiente')
                RETURNING id_solicitud
                """, Integer.class,
                idBeneficiario,
                datos.fechaSolicitud() == null ? LocalDate.now() : datos.fechaSolicitud(),
                datos.motivo(),
                datos.numeroIntegrantes() == null ? numeroIntegrantes : datos.numeroIntegrantes(),
                normalizarPrioridad(datos.prioridad()));
        guardarAlimentos(id, datos.alimentos());
        return buscarPorId(id).orElseThrow();
    }

    public boolean actualizar(int id, CreateRequestRequest datos) {
        int filas = jdbc.update("""
                UPDATE solicitudes
                SET fecha_solicitud = COALESCE(?, fecha_solicitud),
                    motivo = ?, numero_integrantes = COALESCE(?, numero_integrantes),
                    prioridad = COALESCE(?, prioridad)
                WHERE id_solicitud = ? AND estado = 'pendiente'
                """, datos.fechaSolicitud(), datos.motivo(), datos.numeroIntegrantes(),
                datos.prioridad() == null || datos.prioridad().isBlank() ? null : datos.prioridad(), id);
        if (filas == 0) {
            return false;
        }
        jdbc.update("DELETE FROM solicitud_alimentos WHERE id_solicitud = ?", id);
        guardarAlimentos(id, datos.alimentos());
        return true;
    }

    public Optional<Integer> bloquearSiguientePendiente() {
        return jdbc.query("""
                SELECT id_solicitud
                FROM solicitudes
                WHERE estado = 'pendiente' AND id_organizacion IS NULL
                ORDER BY fecha_solicitud, id_solicitud
                LIMIT 1
                FOR UPDATE SKIP LOCKED
                """, (rs, row) -> rs.getInt(1)).stream().findFirst();
    }

    public boolean asignar(int idSolicitud, int idOrganizacion) {
        return jdbc.update("""
                UPDATE solicitudes
                SET id_organizacion = ?, estado = 'asignada'
                WHERE id_solicitud = ? AND estado = 'pendiente' AND id_organizacion IS NULL
                """, idOrganizacion, idSolicitud) > 0;
    }

    public void marcarAtendida(int idSolicitud) {
        jdbc.update("UPDATE solicitudes SET estado = 'atendida' WHERE id_solicitud = ?", idSolicitud);
    }

    public boolean eliminarPendiente(int id) {
        int existente = jdbc.update(
                "DELETE FROM solicitud_alimentos WHERE id_solicitud = ? AND EXISTS "
                        + "(SELECT 1 FROM solicitudes WHERE id_solicitud = ? AND estado = 'pendiente')",
                id, id);
        int solicitud = jdbc.update(
                "DELETE FROM solicitudes WHERE id_solicitud = ? AND estado = 'pendiente'", id);
        return solicitud > 0 || existente > 0;
    }

    private void guardarAlimentos(int idSolicitud, List<RequestFoodItem> alimentos) {
        for (RequestFoodItem item : alimentos) {
            jdbc.update("""
                    INSERT INTO solicitud_alimentos (id_solicitud, id_alimento, cantidad)
                    VALUES (?, ?, ?)
                    """, idSolicitud, item.idAlimento(), item.cantidad());
        }
    }

    private List<Request> agregarAlimentos(List<Request> solicitudes) {
        return solicitudes.stream().map(this::agregarAlimentos).toList();
    }

    private Request agregarAlimentos(Request solicitud) {
        List<RequestFood> alimentos = jdbc.query("""
                SELECT a.id_alimento, a.nombre_alimento, um.abreviatura AS unidad, sa.cantidad
                FROM solicitud_alimentos sa
                JOIN alimentos a USING (id_alimento)
                JOIN unidades_medida um USING (id_unidad)
                WHERE sa.id_solicitud = ?
                ORDER BY a.nombre_alimento
                """, (rs, row) -> new RequestFood(
                rs.getInt("id_alimento"),
                rs.getString("nombre_alimento"),
                rs.getString("unidad"),
                rs.getBigDecimal("cantidad")), solicitud.idSolicitud());
        return new Request(solicitud.idSolicitud(), solicitud.idBeneficiario(),
                solicitud.nombreBeneficiario(), solicitud.fechaSolicitud(), solicitud.motivo(),
                solicitud.numeroIntegrantes(), solicitud.prioridad(), solicitud.estado(),
                solicitud.idOrganizacion(), solicitud.idEntrega(), alimentos);
    }

    private String normalizarPrioridad(String prioridad) {
        return prioridad == null || prioridad.isBlank() ? "media" : prioridad;
    }
}
