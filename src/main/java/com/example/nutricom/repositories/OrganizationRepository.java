package com.example.nutricom.repositories;

import com.example.nutricom.dto.CreateOrganizationRequest;
import com.example.nutricom.models.Organization;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class OrganizationRepository {

    // Convierte cada fila del resultado en un objeto Organization
    private static final RowMapper<Organization> MAPPER = (rs, fila) -> new Organization(
            rs.getInt("id_organizacion"),
            rs.getInt("id_usuario"),
            rs.getString("nombre_organizacion"),
            rs.getString("tipo_organizacion"),
            rs.getString("responsable"),
            rs.getString("direccion"),
            rs.getString("estado"));

    private static final String SELECT = """
            SELECT id_organizacion, id_usuario, nombre_organizacion, tipo_organizacion,
                   responsable, direccion, estado
            FROM organizaciones
            """;

    private final JdbcTemplate jdbc;

    public OrganizationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Organization> listarTodas() {
        return jdbc.query(SELECT + " ORDER BY id_organizacion", MAPPER);
    }

    // ORDER BY id = orden de llegada (el identity siempre crece)
    public List<Organization> listarPorEstado(String estado) {
        return jdbc.query(SELECT + " WHERE estado = ? ORDER BY id_organizacion", MAPPER, estado);
    }

    public Optional<Organization> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE id_organizacion = ?", MAPPER, id).stream().findFirst();
    }

    public Optional<Organization> buscarPorUsuario(int idUsuario) {
        return jdbc.query(SELECT + " WHERE id_usuario = ?", MAPPER, idUsuario).stream().findFirst();
    }

    public Organization crear(int idUsuario, CreateOrganizationRequest datos) {
        String sql = """
                INSERT INTO organizaciones
                    (id_usuario, nombre_organizacion, tipo_organizacion, responsable, direccion, estado)
                VALUES (?, ?, ?, ?, ?, 'pendiente')
                RETURNING id_organizacion
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class, idUsuario, datos.nombreOrganizacion(),
                datos.tipoOrganizacion(), datos.responsable(), datos.direccion());
        return buscarPorId(id).orElseThrow();
    }

    public boolean actualizar(int id, CreateOrganizationRequest datos) {
        String sql = """
                UPDATE organizaciones
                SET nombre_organizacion = ?, tipo_organizacion = ?, responsable = ?, direccion = ?
                WHERE id_organizacion = ?
                """;
        return jdbc.update(sql, datos.nombreOrganizacion(), datos.tipoOrganizacion(),
                datos.responsable(), datos.direccion(), id) > 0;
    }

    public boolean cambiarEstado(int id, String estado) {
        return jdbc.update("UPDATE organizaciones SET estado = ? WHERE id_organizacion = ?", estado, id) > 0;
    }
}
