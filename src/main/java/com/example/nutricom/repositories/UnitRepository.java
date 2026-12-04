package com.example.nutricom.repositories;

import com.example.nutricom.models.Unit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class UnitRepository {

    private static final RowMapper<Unit> MAPPER = (rs, fila) -> new Unit(
            rs.getInt("id_unidad"),
            rs.getString("nombre_unidad"),
            rs.getString("abreviatura"));

    private static final String SELECT = "SELECT id_unidad, nombre_unidad, abreviatura FROM unidades_medida";

    private final JdbcTemplate jdbc;

    public UnitRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Unit> listarTodas() {
        return jdbc.query(SELECT + " ORDER BY nombre_unidad", MAPPER);
    }

    public Optional<Unit> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE id_unidad = ?", MAPPER, id).stream().findFirst();
    }
}
