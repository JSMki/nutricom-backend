package com.example.nutricom.repositories;

import com.example.nutricom.dto.CreateLotRequest;
import com.example.nutricom.models.InventoryOwner;
import com.example.nutricom.models.Lot;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class LotRepository {

    private static final RowMapper<Lot> MAPPER = (rs, fila) -> new Lot(
            rs.getInt("id_lote"),
            rs.getInt("id_inventario"),
            rs.getInt("id_alimento"),
            rs.getString("nombre_alimento"),
            rs.getString("abreviatura"),
            rs.getString("numero_lote"),
            rs.getBigDecimal("cantidad_inicial"),
            rs.getBigDecimal("cantidad_actual"),
            rs.getObject("fecha_recepcion", LocalDate.class),
            rs.getObject("fecha_caducidad", LocalDate.class),
            rs.getObject("fecha_consumo_pref", LocalDate.class),
            rs.getObject("dias_para_caducar", Integer.class),
            rs.getString("aviso"));

    // El aviso se calcula en la base con la fecha de hoy, con las mismas reglas del frontend
    private static final String SELECT = """
            SELECT l.id_lote, l.id_inventario, i.id_alimento, a.nombre_alimento, u.abreviatura,
                   l.numero_lote, l.cantidad_inicial, l.cantidad_actual,
                   l.fecha_recepcion, l.fecha_caducidad, l.fecha_consumo_pref,
                   l.fecha_caducidad - CURRENT_DATE AS dias_para_caducar,
                   CASE
                       WHEN l.fecha_caducidad < CURRENT_DATE THEN 'Caducado'
                       WHEN l.fecha_caducidad <= CURRENT_DATE + 3 THEN 'Caduca pronto'
                       WHEN l.fecha_consumo_pref < CURRENT_DATE THEN 'Pasó consumo preferente'
                       ELSE 'Vigente'
                   END AS aviso
            FROM lotes l
            JOIN inventarios i ON i.id_inventario = l.id_inventario
            JOIN alimentos a ON a.id_alimento = i.id_alimento
            JOIN unidades_medida u ON u.id_unidad = a.id_unidad
            """;

    // Lo que caduca primero, primero (los lotes sin fecha van al final)
    private static final String ORDEN = " ORDER BY l.fecha_caducidad NULLS LAST, l.id_lote";

    private final JdbcTemplate jdbc;

    public LotRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Lot> listarDelDueno(InventoryOwner dueno) {
        return jdbc.query(SELECT + " WHERE (i.id_comercio = ? OR i.id_organizacion = ?)" + ORDEN,
                MAPPER, dueno.idComercio(), dueno.idOrganizacion());
    }

    public List<Lot> listarPorInventario(int idInventario) {
        return jdbc.query(SELECT + " WHERE l.id_inventario = ?" + ORDEN, MAPPER, idInventario);
    }

    public Optional<Lot> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE l.id_lote = ?", MAPPER, id).stream().findFirst();
    }

    public boolean existeNumero(int idInventario, String numeroLote, int idExcluir) {
        String sql = """
                SELECT COUNT(*) FROM lotes
                WHERE id_inventario = ? AND numero_lote = ? AND id_lote <> ?
                """;
        Integer total = jdbc.queryForObject(sql, Integer.class, idInventario, numeroLote, idExcluir);
        return total != null && total > 0;
    }

    public int contarPorInventario(int idInventario) {
        Integer total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM lotes WHERE id_inventario = ?", Integer.class, idInventario);
        return total == null ? 0 : total;
    }

    public Lot crear(CreateLotRequest datos, String numeroLote, BigDecimal cantidadActual) {
        String sql = """
                INSERT INTO lotes (id_inventario, numero_lote, cantidad_inicial, cantidad_actual,
                                   fecha_recepcion, fecha_caducidad, fecha_consumo_pref)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING id_lote
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class,
                datos.idInventario(), numeroLote, datos.cantidadInicial(), cantidadActual,
                datos.fechaRecepcion(), datos.fechaCaducidad(), datos.fechaConsumoPref());
        return buscarPorId(Objects.requireNonNull(id)).orElseThrow();
    }

    public boolean actualizar(int id, CreateLotRequest datos, String numeroLote, BigDecimal cantidadActual) {
        String sql = """
                UPDATE lotes
                SET id_inventario = ?, numero_lote = ?, cantidad_inicial = ?, cantidad_actual = ?,
                    fecha_recepcion = ?, fecha_caducidad = ?, fecha_consumo_pref = ?
                WHERE id_lote = ?
                """;
        return jdbc.update(sql, datos.idInventario(), numeroLote, datos.cantidadInicial(), cantidadActual,
                datos.fechaRecepcion(), datos.fechaCaducidad(), datos.fechaConsumoPref(), id) > 0;
    }

    public boolean eliminar(int id) {
        return jdbc.update("DELETE FROM lotes WHERE id_lote = ?", id) > 0;
    }
}
