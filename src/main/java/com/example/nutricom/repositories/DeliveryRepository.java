package com.example.nutricom.repositories;

import com.example.nutricom.dto.UpdateDeliveryRequest;
import com.example.nutricom.models.Delivery;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class DeliveryRepository {

    private static final String SELECT = """
            SELECT e.id_entrega, e.id_solicitud, e.id_organizacion,
                   o.nombre_organizacion, s.id_beneficiario,
                   trim(concat_ws(' ', b.nombre, b.apellido, b.apellido_materno)) AS nombre_beneficiario,
                   e.fecha_entrega, e.responsable, e.estado, e.observaciones
            FROM entregas e
            JOIN organizaciones o USING (id_organizacion)
            JOIN solicitudes s USING (id_solicitud)
            JOIN v_beneficiarios b USING (id_beneficiario)
            """;

    private static final RowMapper<Delivery> MAPPER = (rs, row) -> new Delivery(
            rs.getInt("id_entrega"),
            rs.getInt("id_solicitud"),
            rs.getInt("id_organizacion"),
            rs.getString("nombre_organizacion"),
            rs.getInt("id_beneficiario"),
            rs.getString("nombre_beneficiario"),
            rs.getObject("fecha_entrega", LocalDate.class),
            rs.getString("responsable"),
            rs.getString("estado"),
            rs.getString("observaciones"));

    private final JdbcTemplate jdbc;

    public DeliveryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Delivery> listarTodas() {
        return jdbc.query(SELECT + " ORDER BY e.id_entrega DESC", MAPPER);
    }

    public List<Delivery> listarPorOrganizacion(int idOrganizacion) {
        return jdbc.query(SELECT + " WHERE e.id_organizacion = ? ORDER BY e.id_entrega DESC",
                MAPPER, idOrganizacion);
    }

    public Optional<Delivery> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE e.id_entrega = ?", MAPPER, id).stream().findFirst();
    }

    public void crear(int idSolicitud, int idOrganizacion) {
        jdbc.update("""
                INSERT INTO entregas (id_solicitud, id_organizacion, estado)
                VALUES (?, ?, 'pendiente')
                """, idSolicitud, idOrganizacion);
    }

    public boolean actualizar(int id, UpdateDeliveryRequest datos) {
        return jdbc.update("""
                UPDATE entregas
                SET fecha_entrega = COALESCE(?, fecha_entrega),
                    responsable = COALESCE(?, responsable),
                    observaciones = COALESCE(?, observaciones)
                WHERE id_entrega = ? AND estado = 'pendiente'
                """, datos.fechaEntrega(), datos.responsable(), datos.observaciones(), id) > 0;
    }

    public boolean marcarEntregada(int id) {
        return jdbc.update("""
                UPDATE entregas
                SET fecha_entrega = COALESCE(fecha_entrega, CURRENT_DATE), estado = 'entregada'
                WHERE id_entrega = ? AND estado = 'pendiente'
                """, id) > 0;
    }
}
