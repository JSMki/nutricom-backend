package com.example.nutricom.repositories;

import com.example.nutricom.dto.CreateRecipeRequest;
import com.example.nutricom.dto.RecipeIngredientRequest;
import com.example.nutricom.models.Recipe;
import com.example.nutricom.models.RecipeIngredient;
import com.example.nutricom.models.Recommendation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class RecipeRepository {

    private static final RowMapper<Recipe> MAPPER = (rs, fila) -> new Recipe(
            rs.getInt("id_receta"),
            rs.getString("nombre_receta"),
            rs.getString("descripcion"),
            rs.getObject("tiempo_preparacion", Integer.class),
            rs.getObject("porciones", Integer.class),
            rs.getBigDecimal("costo_estimado"),
            rs.getBigDecimal("costo_por_porcion"),
            rs.getString("propuesta"),
            rs.getInt("total_ingredientes"));

    private static final RowMapper<RecipeIngredient> INGREDIENTE_MAPPER = (rs, fila) -> new RecipeIngredient(
            rs.getInt("id_receta"),
            rs.getInt("id_alimento"),
            rs.getString("nombre_alimento"),
            rs.getBigDecimal("cantidad"),
            rs.getString("cantidad_texto"),
            rs.getInt("id_unidad"),
            rs.getString("unidad"));

    private static final RowMapper<Recommendation> RECOMENDACION_MAPPER = (rs, fila) -> new Recommendation(
            rs.getInt("id_receta"),
            rs.getString("nombre_receta"),
            rs.getString("descripcion"),
            rs.getObject("tiempo_preparacion", Integer.class),
            rs.getObject("porciones", Integer.class),
            rs.getBigDecimal("costo_estimado"),
            rs.getBigDecimal("costo_por_porcion"),
            rs.getBigDecimal("costo_para_mi_familia"),
            rs.getBoolean("alcanza_para_mi_familia"),
            rs.getString("ingredientes"));

    // NULLIF evita dividir entre 0 si una receta no tiene porciones
    private static final String SELECT = """
            SELECT r.id_receta, r.nombre_receta, r.descripcion, r.tiempo_preparacion, r.porciones,
                   r.costo_estimado, ROUND(r.costo_estimado / NULLIF(r.porciones, 0), 2) AS costo_por_porcion,
                   r.propuesta, COUNT(ri.id_alimento) AS total_ingredientes
            FROM recetas r
            LEFT JOIN receta_ingredientes ri ON ri.id_receta = r.id_receta
            """;

    private static final String AGRUPAR = " GROUP BY r.id_receta";

    private final JdbcTemplate jdbc;

    public RecipeRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ---- recetas ----

    public List<Recipe> listarTodas() {
        return jdbc.query(SELECT + AGRUPAR + " ORDER BY r.nombre_receta", MAPPER);
    }

    public Optional<Recipe> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE r.id_receta = ?" + AGRUPAR, MAPPER, id).stream().findFirst();
    }

    public int crear(CreateRecipeRequest datos) {
        String sql = """
                INSERT INTO recetas
                    (nombre_receta, descripcion, tiempo_preparacion, porciones, costo_estimado, propuesta)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING id_receta
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class, datos.nombreReceta(), datos.descripcion(),
                datos.tiempoPreparacion(), datos.porciones(), datos.costoEstimado(), datos.propuesta());
        return Objects.requireNonNull(id);
    }

    public boolean actualizar(int id, CreateRecipeRequest datos) {
        String sql = """
                UPDATE recetas
                SET nombre_receta = ?, descripcion = ?, tiempo_preparacion = ?, porciones = ?,
                    costo_estimado = ?, propuesta = ?
                WHERE id_receta = ?
                """;
        return jdbc.update(sql, datos.nombreReceta(), datos.descripcion(), datos.tiempoPreparacion(),
                datos.porciones(), datos.costoEstimado(), datos.propuesta(), id) > 0;
    }

    public boolean eliminar(int id) {
        return jdbc.update("DELETE FROM recetas WHERE id_receta = ?", id) > 0;
    }

    // ---- receta_ingredientes ----

    // Si el ingrediente no trae unidad propia, se usa la del alimento (COALESCE)
    public List<RecipeIngredient> listarIngredientes(int idReceta) {
        String sql = """
                SELECT ri.id_receta, ri.id_alimento, a.nombre_alimento, ri.cantidad, ri.cantidad_texto,
                       u.id_unidad, u.abreviatura AS unidad
                FROM receta_ingredientes ri
                JOIN alimentos a ON a.id_alimento = ri.id_alimento
                JOIN unidades_medida u ON u.id_unidad = COALESCE(ri.id_unidad, a.id_unidad)
                WHERE ri.id_receta = ?
                ORDER BY a.nombre_alimento
                """;
        return jdbc.query(sql, INGREDIENTE_MAPPER, idReceta);
    }

    public void agregarIngrediente(int idReceta, RecipeIngredientRequest item) {
        String sql = """
                INSERT INTO receta_ingredientes (id_receta, id_alimento, cantidad, cantidad_texto, id_unidad)
                VALUES (?, ?, ?, ?, ?)
                """;
        jdbc.update(sql, idReceta, item.idAlimento(), item.cantidad(), item.cantidadTexto(), item.idUnidad());
    }

    public void borrarIngredientes(int idReceta) {
        jdbc.update("DELETE FROM receta_ingredientes WHERE id_receta = ?", idReceta);
    }

    // ---- recomendaciones ----

    // Lo que costaría cocinarla para toda la familia: costo por porción × integrantes.
    // STRING_AGG junta los nombres de los ingredientes en un solo texto.
    private static final String RECOMENDADAS = """
            SELECT r.id_receta, r.nombre_receta, r.descripcion, r.tiempo_preparacion, r.porciones,
                   r.costo_estimado,
                   ROUND(r.costo_estimado / r.porciones, 2) AS costo_por_porcion,
                   ROUND(r.costo_estimado / r.porciones * ?, 2) AS costo_para_mi_familia,
                   (r.porciones >= ?) AS alcanza_para_mi_familia,
                   STRING_AGG(a.nombre_alimento, ', ' ORDER BY a.nombre_alimento) AS ingredientes
            FROM recetas r
            LEFT JOIN receta_ingredientes ri ON ri.id_receta = r.id_receta
            LEFT JOIN alimentos a ON a.id_alimento = ri.id_alimento
            WHERE r.costo_estimado IS NOT NULL AND r.porciones > 0
            GROUP BY r.id_receta
            """;

    private static final String ORDEN_RECOMENDADAS = " ORDER BY costo_para_mi_familia, r.nombre_receta";

    public List<Recommendation> recomendadas(int integrantes) {
        return jdbc.query(RECOMENDADAS + ORDEN_RECOMENDADAS, RECOMENDACION_MAPPER, integrantes, integrantes);
    }

    // Solo las que caben en el presupuesto de la familia
    public List<Recommendation> recomendadasConPresupuesto(int integrantes, BigDecimal presupuesto) {
        String sql = RECOMENDADAS
                + " HAVING ROUND(r.costo_estimado / r.porciones * ?, 2) <= ?"
                + ORDEN_RECOMENDADAS;
        return jdbc.query(sql, RECOMENDACION_MAPPER, integrantes, integrantes, integrantes, presupuesto);
    }
}