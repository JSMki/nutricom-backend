package com.example.nutricom.repositories;

import com.example.nutricom.dto.DonationItemRequest;
import com.example.nutricom.models.Donation;
import com.example.nutricom.models.DonationDetail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class DonationRepository {

    private static final RowMapper<Donation> MAPPER = (rs, fila) -> new Donation(
            rs.getInt("id_donacion"),
            rs.getInt("id_comercio"),
            rs.getString("nombre_comercial"),
            rs.getObject("fecha_donacion", LocalDate.class),
            rs.getBigDecimal("cantidad_total"),
            rs.getString("estado"),
            rs.getString("observaciones"),
            rs.getObject("id_organizacion", Integer.class),
            rs.getString("nombre_organizacion"));

    private static final RowMapper<DonationDetail> DETALLE_MAPPER = (rs, fila) -> new DonationDetail(
            rs.getInt("id_donacion"),
            rs.getInt("id_alimento"),
            rs.getString("nombre_alimento"),
            rs.getBigDecimal("cantidad"),
            rs.getObject("fecha_recepcion", LocalDate.class),
            rs.getObject("fecha_caducidad", LocalDate.class),
            rs.getObject("fecha_consumo_pref", LocalDate.class));

    // La organización sale del reclamo aceptado. Es LEFT JOIN porque una donación
    // disponible todavía no tiene reclamo aceptado y aun así debe aparecer.
    private static final String SELECT = """
            SELECT d.id_donacion, d.id_comercio, c.nombre_comercial, d.fecha_donacion,
                   d.cantidad_total, d.estado, d.observaciones,
                   r.id_organizacion, o.nombre_organizacion
            FROM donaciones d
            JOIN comercios c ON c.id_comercio = d.id_comercio
            LEFT JOIN reclamos_donaciones r
                   ON r.id_donacion = d.id_donacion AND r.estado = 'aceptado'
            LEFT JOIN organizaciones o ON o.id_organizacion = r.id_organizacion
            """;

    private static final String ORDEN = " ORDER BY d.fecha_donacion DESC, d.id_donacion DESC";

    private final JdbcTemplate jdbc;

    public DonationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ---- donaciones ----

    public List<Donation> listarTodas() {
        return jdbc.query(SELECT + ORDEN, MAPPER);
    }

    public List<Donation> listarPorEstado(String estado) {
        return jdbc.query(SELECT + " WHERE d.estado = ?" + ORDEN, MAPPER, estado);
    }

    public List<Donation> listarPorComercio(int idComercio) {
        return jdbc.query(SELECT + " WHERE d.id_comercio = ?" + ORDEN, MAPPER, idComercio);
    }

    // Las donaciones que se le asignaron a una organización
    public List<Donation> listarRecibidas(int idOrganizacion) {
        return jdbc.query(SELECT + " WHERE r.id_organizacion = ?" + ORDEN, MAPPER, idOrganizacion);
    }

    public Optional<Donation> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE d.id_donacion = ?", MAPPER, id).stream().findFirst();
    }

    // Regresa solo el id: los detalles se guardan después y entonces se vuelve a consultar
    public int crear(int idComercio, String observaciones, BigDecimal cantidadTotal) {
        String sql = """
                INSERT INTO donaciones (id_comercio, observaciones, cantidad_total)
                VALUES (?, ?, ?)
                RETURNING id_donacion
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class, idComercio, observaciones, cantidadTotal);
        return Objects.requireNonNull(id);
    }

    public boolean actualizar(int id, String observaciones, BigDecimal cantidadTotal) {
        String sql = "UPDATE donaciones SET observaciones = ?, cantidad_total = ? WHERE id_donacion = ?";
        return jdbc.update(sql, observaciones, cantidadTotal, id) > 0;
    }

    public boolean cambiarEstado(int id, String estado) {
        return jdbc.update("UPDATE donaciones SET estado = ? WHERE id_donacion = ?", estado, id) > 0;
    }

    public boolean eliminar(int id) {
        return jdbc.update("DELETE FROM donaciones WHERE id_donacion = ?", id) > 0;
    }

    // ---- detalle_donaciones ----

    public List<DonationDetail> listarDetalles(int idDonacion) {
        String sql = """
                SELECT dd.id_donacion, dd.id_alimento, a.nombre_alimento, dd.cantidad,
                       dd.fecha_recepcion, dd.fecha_caducidad, dd.fecha_consumo_pref
                FROM detalle_donaciones dd
                JOIN alimentos a ON a.id_alimento = dd.id_alimento
                WHERE dd.id_donacion = ?
                ORDER BY a.nombre_alimento
                """;
        return jdbc.query(sql, DETALLE_MAPPER, idDonacion);
    }

    public void agregarDetalle(int idDonacion, DonationItemRequest item) {
        String sql = """
                INSERT INTO detalle_donaciones
                    (id_donacion, id_alimento, cantidad, fecha_caducidad, fecha_consumo_pref)
                VALUES (?, ?, ?, ?, ?)
                """;
        jdbc.update(sql, idDonacion, item.idAlimento(), item.cantidad(),
                item.fechaCaducidad(), item.fechaConsumoPref());
    }

    public void borrarDetalles(int idDonacion) {
        jdbc.update("DELETE FROM detalle_donaciones WHERE id_donacion = ?", idDonacion);
    }

    // La organización confirma que la recogió: se guarda la fecha de recepción
    public void marcarRecibida(int idDonacion) {
        jdbc.update("UPDATE detalle_donaciones SET fecha_recepcion = CURRENT_DATE WHERE id_donacion = ?",
                idDonacion);
    }
}