package com.example.nutricom.repositories;

import com.example.nutricom.dto.CreateCommerceRequest;
import com.example.nutricom.models.Commerce;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class CommerceRepository {

    private static final RowMapper<Commerce> MAPPER = (rs, fila) -> new Commerce(
            rs.getInt("id_comercio"),
            rs.getInt("id_usuario"),
            rs.getString("nombre_comercial"),
            rs.getString("razon_social"),
            rs.getString("tipo_comercio"),
            rs.getString("direccion"),
            rs.getString("colonia"));

    private static final String SELECT = """
            SELECT id_comercio, id_usuario, nombre_comercial, razon_social,
                   tipo_comercio, direccion, colonia
            FROM comercios
            """;

    private final JdbcTemplate jdbc;

    public CommerceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Commerce> listarTodos() {
        return jdbc.query(SELECT + " ORDER BY nombre_comercial", MAPPER);
    }

    public Optional<Commerce> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE id_comercio = ?", MAPPER, id).stream().findFirst();
    }

    public Optional<Commerce> buscarPorUsuario(int idUsuario) {
        return jdbc.query(SELECT + " WHERE id_usuario = ?", MAPPER, idUsuario).stream().findFirst();
    }

    public Commerce crear(int idUsuario, CreateCommerceRequest datos) {
        String sql = """
                INSERT INTO comercios
                    (id_usuario, nombre_comercial, razon_social, tipo_comercio, direccion, colonia)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING id_comercio
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class, idUsuario, datos.nombreComercial(),
                datos.razonSocial(), datos.tipoComercio(), datos.direccion(), datos.colonia());
        return buscarPorId(Objects.requireNonNull(id)).orElseThrow();
    }

    public boolean actualizar(int id, CreateCommerceRequest datos) {
        String sql = """
                UPDATE comercios
                SET nombre_comercial = ?, razon_social = ?, tipo_comercio = ?, direccion = ?, colonia = ?
                WHERE id_comercio = ?
                """;
        return jdbc.update(sql, datos.nombreComercial(), datos.razonSocial(), datos.tipoComercio(),
                datos.direccion(), datos.colonia(), id) > 0;
    }

    public boolean eliminar(int id) {
        return jdbc.update("DELETE FROM comercios WHERE id_comercio = ?", id) > 0;
    }
}
