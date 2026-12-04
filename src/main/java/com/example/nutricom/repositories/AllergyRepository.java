package com.example.nutricom.repositories;

import com.example.nutricom.models.Allergy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Repository
public class AllergyRepository {

    private final JdbcTemplate jdbc;

    public AllergyRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Allergy> listarCatalogo() {
        return jdbc.query("""
                SELECT id_alergia, nombre_alergia
                FROM alergias
                ORDER BY nombre_alergia
                """, (rs, row) -> new Allergy(rs.getInt("id_alergia"), rs.getString("nombre_alergia")));
    }

    public List<Allergy> listarPorBeneficiario(int idBeneficiario) {
        return jdbc.query("""
                SELECT a.id_alergia, a.nombre_alergia
                FROM beneficiario_alergias ba
                JOIN alergias a ON a.id_alergia = ba.id_alergia
                WHERE ba.id_beneficiario = ?
                ORDER BY a.nombre_alergia
                """, (rs, row) -> new Allergy(rs.getInt("id_alergia"), rs.getString("nombre_alergia")),
                idBeneficiario);
    }

    public boolean existenTodas(List<Integer> ids) {
        if (ids.isEmpty()) {
            return true;
        }
        List<Integer> unicos = ids.stream().distinct().toList();
        String placeholders = unicos.stream().map(id -> "?").collect(Collectors.joining(", "));
        Integer existentes = jdbc.queryForObject(
                "SELECT COUNT(*) FROM alergias WHERE id_alergia IN (" + placeholders + ")",
                Integer.class, unicos.toArray());
        return existentes != null && existentes == unicos.size();
    }

    public void eliminarRelaciones(int idBeneficiario) {
        jdbc.update("DELETE FROM beneficiario_alergias WHERE id_beneficiario = ?", idBeneficiario);
    }

    public void insertarRelaciones(int idBeneficiario, List<Integer> ids) {
        if (ids.isEmpty()) {
            return;
        }
        jdbc.batchUpdate("INSERT INTO beneficiario_alergias (id_alergia, id_beneficiario) VALUES (?, ?)",
                ids, ids.size(), (statement, idAlergia) -> {
                    statement.setInt(1, idAlergia);
                    statement.setInt(2, idBeneficiario);
                });
    }
}
