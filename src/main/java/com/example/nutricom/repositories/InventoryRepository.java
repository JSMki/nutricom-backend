package com.example.nutricom.repositories;

import com.example.nutricom.models.Inventory;
import com.example.nutricom.models.InventoryOwner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class InventoryRepository {

    private static final RowMapper<Inventory> MAPPER = (rs, fila) -> new Inventory(
            rs.getInt("id_inventario"),
            rs.getObject("id_comercio", Integer.class),
            rs.getObject("id_organizacion", Integer.class),
            rs.getInt("id_alimento"),
            rs.getString("nombre_alimento"),
            rs.getString("abreviatura"),
            rs.getBigDecimal("cantidad_disponible"),
            rs.getInt("total_lotes"),
            rs.getObject("proxima_caducidad", LocalDate.class),
            rs.getObject("fecha_actualizacion", LocalDateTime.class),
            rs.getString("estado"));

    // Cada inventario con su alimento, cuántos lotes tiene y la caducidad más cercana
    // (solo de los lotes a los que todavía les queda algo)
    private static final String SELECT = """
            SELECT i.id_inventario, i.id_comercio, i.id_organizacion, i.id_alimento,
                   a.nombre_alimento, u.abreviatura, i.cantidad_disponible,
                   COUNT(l.id_lote) AS total_lotes,
                   MIN(l.fecha_caducidad) FILTER (WHERE l.cantidad_actual > 0) AS proxima_caducidad,
                   i.fecha_actualizacion, i.estado
            FROM inventarios i
            JOIN alimentos a ON a.id_alimento = i.id_alimento
            JOIN unidades_medida u ON u.id_unidad = a.id_unidad
            LEFT JOIN lotes l ON l.id_inventario = i.id_inventario
            """;

    private static final String AGRUPAR = " GROUP BY i.id_inventario, a.nombre_alimento, u.abreviatura";

    private final JdbcTemplate jdbc;

    public InventoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // El dueño trae un id y el otro en null; "= NULL" nunca es verdadero, así que el OR
    // solo encuentra los inventarios del dueño que sí viene
    public List<Inventory> listarDelDueno(InventoryOwner dueno) {
        return jdbc.query(SELECT + " WHERE (i.id_comercio = ? OR i.id_organizacion = ?)" + AGRUPAR
                        + " ORDER BY a.nombre_alimento",
                MAPPER, dueno.idComercio(), dueno.idOrganizacion());
    }

    public Optional<Inventory> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE i.id_inventario = ?" + AGRUPAR, MAPPER, id).stream().findFirst();
    }

    public boolean existeAlimento(int idAlimento) {
        Integer total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM alimentos WHERE id_alimento = ?", Integer.class, idAlimento);
        return total != null && total > 0;
    }

    // ¿El dueño ya tiene un inventario de ese alimento? (sin contar el que se edita)
    public boolean existeDelDueno(InventoryOwner dueno, int idAlimento, int idExcluir) {
        String sql = """
                SELECT COUNT(*) FROM inventarios
                WHERE (id_comercio = ? OR id_organizacion = ?)
                  AND id_alimento = ? AND id_inventario <> ?
                """;
        Integer total = jdbc.queryForObject(sql, Integer.class,
                dueno.idComercio(), dueno.idOrganizacion(), idAlimento, idExcluir);
        return total != null && total > 0;
    }

    public Inventory crear(InventoryOwner dueno, int idAlimento, String estado) {
        String sql = """
                INSERT INTO inventarios (id_comercio, id_organizacion, id_alimento, estado)
                VALUES (?, ?, ?, ?)
                RETURNING id_inventario
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class,
                dueno.idComercio(), dueno.idOrganizacion(), idAlimento, estado);
        return buscarPorId(Objects.requireNonNull(id)).orElseThrow();
    }

    public boolean actualizar(int id, int idAlimento, String estado) {
        String sql = """
                UPDATE inventarios SET id_alimento = ?, estado = ?, fecha_actualizacion = CURRENT_TIMESTAMP
                WHERE id_inventario = ?
                """;
        return jdbc.update(sql, idAlimento, estado, id) > 0;
    }

    // La cantidad disponible siempre es la suma de lo que les queda a sus lotes
    public void recalcularCantidad(int id) {
        String sql = """
                UPDATE inventarios
                SET cantidad_disponible = (SELECT COALESCE(SUM(cantidad_actual), 0)
                                           FROM lotes WHERE id_inventario = ?),
                    fecha_actualizacion = CURRENT_TIMESTAMP
                WHERE id_inventario = ?
                """;
        jdbc.update(sql, id, id);
    }

    public boolean eliminar(int id) {
        return jdbc.update("DELETE FROM inventarios WHERE id_inventario = ?", id) > 0;
    }
}