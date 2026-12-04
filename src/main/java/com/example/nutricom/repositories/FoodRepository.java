package com.example.nutricom.repositories;

import com.example.nutricom.dto.CreateFoodRequest;
import com.example.nutricom.models.Food;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class FoodRepository {

    private static final RowMapper<Food> MAPPER = (rs, fila) -> new Food(
            rs.getInt("id_alimento"),
            rs.getString("nombre_alimento"),
            rs.getString("descripcion"),
            rs.getInt("id_categoria"),
            rs.getString("nombre_categoria"),
            rs.getInt("id_unidad"),
            rs.getString("nombre_unidad"),
            rs.getString("abreviatura"),
            rs.getBigDecimal("calorias_porcion"),
            rs.getBigDecimal("proteinas"),
            rs.getBigDecimal("carbohidratos"),
            rs.getBigDecimal("grasas"),
            rs.getString("estado"));

    // Cada alimento con el nombre de su categoría y su unidad
    private static final String SELECT = """
            SELECT a.id_alimento, a.nombre_alimento, a.descripcion,
                   a.id_categoria, c.nombre_categoria,
                   a.id_unidad, u.nombre_unidad, u.abreviatura,
                   a.calorias_porcion, a.proteinas, a.carbohidratos, a.grasas, a.estado
            FROM alimentos a
            JOIN categorias c ON c.id_categoria = a.id_categoria
            JOIN unidades_medida u ON u.id_unidad = a.id_unidad
            """;

    private static final String ORDEN = " ORDER BY a.nombre_alimento";

    private final JdbcTemplate jdbc;

    public FoodRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Food> listarTodos() {
        return jdbc.query(SELECT + ORDEN, MAPPER);
    }

    public List<Food> listarPorEstado(String estado) {
        return jdbc.query(SELECT + " WHERE a.estado = ?" + ORDEN, MAPPER, estado);
    }

    public List<Food> listarPorCategoria(int idCategoria) {
        return jdbc.query(SELECT + " WHERE a.id_categoria = ?" + ORDEN, MAPPER, idCategoria);
    }

    public Optional<Food> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE a.id_alimento = ?", MAPPER, id).stream().findFirst();
    }

    public Food crear(CreateFoodRequest datos, String estado) {
        String sql = """
                INSERT INTO alimentos
                    (nombre_alimento, descripcion, id_categoria, id_unidad,
                     calorias_porcion, proteinas, carbohidratos, grasas, estado)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id_alimento
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class,
                datos.nombreAlimento(), datos.descripcion(), datos.idCategoria(), datos.idUnidad(),
                datos.caloriasPorcion(), datos.proteinas(), datos.carbohidratos(), datos.grasas(), estado);
        return buscarPorId(Objects.requireNonNull(id)).orElseThrow();
    }

    public boolean actualizar(int id, CreateFoodRequest datos, String estado) {
        String sql = """
                UPDATE alimentos
                SET nombre_alimento = ?, descripcion = ?, id_categoria = ?, id_unidad = ?,
                    calorias_porcion = ?, proteinas = ?, carbohidratos = ?, grasas = ?, estado = ?
                WHERE id_alimento = ?
                """;
        return jdbc.update(sql,
                datos.nombreAlimento(), datos.descripcion(), datos.idCategoria(), datos.idUnidad(),
                datos.caloriasPorcion(), datos.proteinas(), datos.carbohidratos(), datos.grasas(), estado,
                id) > 0;
    }

    public boolean eliminar(int id) {
        return jdbc.update("DELETE FROM alimentos WHERE id_alimento = ?", id) > 0;
    }
}
