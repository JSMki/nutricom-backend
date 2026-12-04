package com.example.nutricom.repositories;

import com.example.nutricom.models.DonationClaim;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class ClaimRepository {

    private static final RowMapper<DonationClaim> MAPPER = (rs, fila) -> new DonationClaim(
            rs.getInt("id_reclamo"),
            rs.getInt("id_donacion"),
            rs.getInt("id_organizacion"),
            rs.getString("nombre_organizacion"),
            rs.getObject("fecha_reclamo", LocalDateTime.class),
            rs.getString("estado"),
            rs.getString("observaciones"));

    private static final String SELECT = """
            SELECT r.id_reclamo, r.id_donacion, r.id_organizacion, o.nombre_organizacion,
                   r.fecha_reclamo, r.estado, r.observaciones
            FROM reclamos_donaciones r
            JOIN organizaciones o ON o.id_organizacion = r.id_organizacion
            """;

    // Orden de llegada: el primero que reclamó va primero
    private static final String ORDEN_LLEGADA = " ORDER BY r.fecha_reclamo, r.id_reclamo";

    private final JdbcTemplate jdbc;

    public ClaimRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<DonationClaim> listarPorDonacion(int idDonacion) {
        return jdbc.query(SELECT + " WHERE r.id_donacion = ?" + ORDEN_LLEGADA, MAPPER, idDonacion);
    }

    public List<DonationClaim> listarPorDonacionYEstado(int idDonacion, String estado) {
        return jdbc.query(SELECT + " WHERE r.id_donacion = ? AND r.estado = ?" + ORDEN_LLEGADA,
                MAPPER, idDonacion, estado);
    }

    public List<DonationClaim> listarPorOrganizacion(int idOrganizacion) {
        return jdbc.query(SELECT + " WHERE r.id_organizacion = ? ORDER BY r.fecha_reclamo DESC",
                MAPPER, idOrganizacion);
    }

    public Optional<DonationClaim> buscarPorId(int idReclamo) {
        return jdbc.query(SELECT + " WHERE r.id_reclamo = ?", MAPPER, idReclamo).stream().findFirst();
    }

    public boolean existe(int idDonacion, int idOrganizacion) {
        String sql = "SELECT COUNT(*) FROM reclamos_donaciones WHERE id_donacion = ? AND id_organizacion = ?";
        Integer total = jdbc.queryForObject(sql, Integer.class, idDonacion, idOrganizacion);
        return total != null && total > 0;
    }

    public DonationClaim crear(int idDonacion, int idOrganizacion, String observaciones) {
        String sql = """
                INSERT INTO reclamos_donaciones (id_donacion, id_organizacion, observaciones)
                VALUES (?, ?, ?)
                RETURNING id_reclamo
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class, idDonacion, idOrganizacion, observaciones);
        return buscarPorId(Objects.requireNonNull(id)).orElseThrow();
    }

    public boolean cambiarEstado(int idReclamo, String estado) {
        return jdbc.update("UPDATE reclamos_donaciones SET estado = ? WHERE id_reclamo = ?",
                estado, idReclamo) > 0;
    }

    // Cuando se acepta uno, los que seguían esperando se rechazan
    public int rechazarPendientes(int idDonacion) {
        String sql = """
                UPDATE reclamos_donaciones SET estado = 'rechazado'
                WHERE id_donacion = ? AND estado = 'solicitado'
                """;
        return jdbc.update(sql, idDonacion);
    }

    public void eliminarPorDonacion(int idDonacion) {
        jdbc.update("DELETE FROM reclamos_donaciones WHERE id_donacion = ?", idDonacion);
    }
}