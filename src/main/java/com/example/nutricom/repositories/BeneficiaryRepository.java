package com.example.nutricom.repositories;

import com.example.nutricom.dto.CreateBeneficiaryRequest;
import com.example.nutricom.models.Beneficiary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class BeneficiaryRepository {

    private static final RowMapper<Beneficiary> MAPPER = (rs, row) -> new Beneficiary(
            rs.getInt("id_beneficiario"),
            rs.getObject("id_usuario", Integer.class),
            rs.getString("nombre"),
            rs.getString("apellido"),
            rs.getString("apellido_materno"),
            rs.getString("telefono"),
            rs.getString("correo"),
            rs.getInt("numero_integrantes"),
            rs.getObject("id_colonia", Integer.class),
            rs.getString("colonia"),
            rs.getString("calle"),
            rs.getString("numero"),
            rs.getString("direccion"),
            rs.getObject("id_organizacion", Integer.class));

    private static final String SELECT = """
            SELECT id_beneficiario, id_usuario, nombre, apellido, apellido_materno,
                   telefono, correo, numero_integrantes, id_colonia, colonia,
                   calle, numero, direccion, id_organizacion
            FROM v_beneficiarios
            """;

    private final JdbcTemplate jdbc;

    public BeneficiaryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Beneficiary> listarTodos() {
        return jdbc.query(SELECT + " ORDER BY id_beneficiario", MAPPER);
    }

    public List<Beneficiary> listarPorOrganizacion(int idOrganizacion) {
        return jdbc.query(SELECT + " WHERE id_organizacion = ? ORDER BY id_beneficiario",
                MAPPER, idOrganizacion);
    }

    public Optional<Beneficiary> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE id_beneficiario = ?", MAPPER, id).stream().findFirst();
    }

    public Optional<Beneficiary> buscarPorUsuario(int idUsuario) {
        return jdbc.query(SELECT + " WHERE id_usuario = ?", MAPPER, idUsuario).stream().findFirst();
    }

    public boolean existeColonia(int idColonia) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM colonias WHERE id_colonia = ?)",
                Boolean.class, idColonia));
    }

    public Beneficiary crearParaUsuario(int idUsuario, CreateBeneficiaryRequest datos) {
        String sql = """
                INSERT INTO beneficiarios
                    (id_usuario, nombre, apellido, apellido_materno, telefono, correo,
                     numero_integrantes, id_colonia, colonia, calle, numero, direccion)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id_beneficiario
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class, idUsuario, datos.nombre(), datos.apellido(),
                datos.apellidoMaterno(), datos.telefono(), datos.correo(), datos.numeroIntegrantes(),
                datos.idColonia(), datos.colonia(), datos.calle(), datos.numero(), datos.direccion());
        return buscarPorId(id).orElseThrow();
    }

    public Beneficiary crearRegistradoPorOrganizacion(int idOrganizacion, CreateBeneficiaryRequest datos) {
        String sql = """
                INSERT INTO beneficiarios
                    (id_organizacion, nombre, apellido, apellido_materno, telefono, correo,
                     numero_integrantes, id_colonia, colonia, calle, numero, direccion)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id_beneficiario
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class, idOrganizacion, datos.nombre(), datos.apellido(),
                datos.apellidoMaterno(), datos.telefono(), datos.correo(), datos.numeroIntegrantes(),
                datos.idColonia(), datos.colonia(), datos.calle(), datos.numero(), datos.direccion());
        return buscarPorId(id).orElseThrow();
    }

    public boolean actualizar(int id, CreateBeneficiaryRequest datos) {
        String sql = """
                UPDATE beneficiarios
                SET nombre = ?, apellido = ?, apellido_materno = ?, telefono = ?, correo = ?,
                    numero_integrantes = ?, id_colonia = ?, colonia = ?, calle = ?, numero = ?, direccion = ?
                WHERE id_beneficiario = ?
                """;
        return jdbc.update(sql, datos.nombre(), datos.apellido(), datos.apellidoMaterno(), datos.telefono(),
                datos.correo(), datos.numeroIntegrantes(), datos.idColonia(), datos.colonia(),
                datos.calle(), datos.numero(), datos.direccion(), id) > 0;
    }

    public boolean eliminar(int id) {
        return jdbc.update("DELETE FROM beneficiarios WHERE id_beneficiario = ?", id) > 0;
    }
}
