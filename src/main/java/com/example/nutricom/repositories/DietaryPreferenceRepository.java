package com.example.nutricom.repositories;

import com.example.nutricom.models.DietaryPreference;
import com.example.nutricom.models.PreferenceType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Repository
public class DietaryPreferenceRepository {

    private final JdbcTemplate jdbc;

    public DietaryPreferenceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<PreferenceType> listarCatalogo() {
        return jdbc.query("""
                SELECT id_tipo_preferencia, nombre_tipo, descripcion
                FROM tipos_preferencia
                ORDER BY nombre_tipo
                """, (rs, row) -> new PreferenceType(
                rs.getInt("id_tipo_preferencia"), rs.getString("nombre_tipo"), rs.getString("descripcion")));
    }

    public List<DietaryPreference> listarPorBeneficiario(int idBeneficiario) {
        return jdbc.query("""
                SELECT p.id_preferencia, p.id_tipo_preferencia,
                       COALESCE(t.nombre_tipo, p.tipo_preferencia) AS tipo_preferencia,
                       p.descripcion, p.observaciones
                FROM preferencias_alimentarias p
                LEFT JOIN tipos_preferencia t ON t.id_tipo_preferencia = p.id_tipo_preferencia
                WHERE p.id_beneficiario = ?
                ORDER BY p.id_preferencia
                """, (rs, row) -> new DietaryPreference(
                rs.getInt("id_preferencia"),
                rs.getObject("id_tipo_preferencia", Integer.class),
                rs.getString("tipo_preferencia"),
                rs.getString("descripcion"),
                rs.getString("observaciones")), idBeneficiario);
    }

    public boolean existenTodosLosTipos(List<Integer> ids) {
        if (ids.isEmpty()) {
            return true;
        }
        List<Integer> unicos = ids.stream().distinct().toList();
        String placeholders = unicos.stream().map(id -> "?").collect(Collectors.joining(", "));
        Integer existentes = jdbc.queryForObject(
                "SELECT COUNT(*) FROM tipos_preferencia WHERE id_tipo_preferencia IN (" + placeholders + ")",
                Integer.class, unicos.toArray());
        return existentes != null && existentes == unicos.size();
    }

    public String buscarNombreTipo(int idTipoPreferencia) {
        return jdbc.queryForObject(
                "SELECT nombre_tipo FROM tipos_preferencia WHERE id_tipo_preferencia = ?",
                String.class, idTipoPreferencia);
    }

    public void eliminarRelaciones(int idBeneficiario) {
        jdbc.update("DELETE FROM preferencias_alimentarias WHERE id_beneficiario = ?", idBeneficiario);
    }

    public void insertar(int idBeneficiario, int idTipoPreferencia, String nombreTipo,
                         String descripcion, String observaciones) {
        jdbc.update("""
                INSERT INTO preferencias_alimentarias
                    (id_beneficiario, id_tipo_preferencia, tipo_preferencia, descripcion, observaciones)
                VALUES (?, ?, ?, ?, ?)
                """, idBeneficiario, idTipoPreferencia, nombreTipo, descripcion, observaciones);
    }
}
