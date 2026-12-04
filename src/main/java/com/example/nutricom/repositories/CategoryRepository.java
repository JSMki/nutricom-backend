package com.example.nutricom.repositories;

import com.example.nutricom.dto.CreateCategoryRequest;
import com.example.nutricom.models.Category;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class CategoryRepository {

    private static final RowMapper<Category> MAPPER = (rs, fila) -> new Category(
            rs.getInt("id_categoria"),
            rs.getString("nombre_categoria"),
            rs.getString("descripcion"),
            rs.getString("estado"),
            rs.getInt("total_alimentos"));

    // LEFT JOIN + COUNT: una categoría sin alimentos sale con 0
    private static final String SELECT = """
            SELECT c.id_categoria, c.nombre_categoria, c.descripcion, c.estado,
                   COUNT(a.id_alimento) AS total_alimentos
            FROM categorias c
            LEFT JOIN alimentos a ON a.id_categoria = c.id_categoria
            """;

    private static final String AGRUPAR = " GROUP BY c.id_categoria";

    private final JdbcTemplate jdbc;

    public CategoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Category> listarTodas() {
        return jdbc.query(SELECT + AGRUPAR + " ORDER BY c.nombre_categoria", MAPPER);
    }

    public Optional<Category> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE c.id_categoria = ?" + AGRUPAR, MAPPER, id).stream().findFirst();
    }

    public Category crear(CreateCategoryRequest datos, String estado) {
        String sql = """
                INSERT INTO categorias (nombre_categoria, descripcion, estado)
                VALUES (?, ?, ?)
                RETURNING id_categoria
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class,
                datos.nombreCategoria(), datos.descripcion(), estado);
        return buscarPorId(Objects.requireNonNull(id)).orElseThrow();
    }

    public boolean actualizar(int id, CreateCategoryRequest datos, String estado) {
        String sql = """
                UPDATE categorias SET nombre_categoria = ?, descripcion = ?, estado = ?
                WHERE id_categoria = ?
                """;
        return jdbc.update(sql, datos.nombreCategoria(), datos.descripcion(), estado, id) > 0;
    }

    public boolean eliminar(int id) {
        return jdbc.update("DELETE FROM categorias WHERE id_categoria = ?", id) > 0;
    }
}
