package com.example.nutricom.repositories;

import com.example.nutricom.models.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class UsuarioRepository {

    private static final RowMapper<User> MAPPER = (rs, fila) -> new User(
            rs.getInt("id_usuario"),
            rs.getString("nombre_usuario"),
            rs.getString("correo"),
            rs.getString("contrasena_hash"),
            rs.getString("telefono"),
            rs.getTimestamp("fecha_registro").toLocalDateTime(),
            rs.getString("estado"),
            rs.getString("nombre_rol"));

    private static final String SELECT = """
            SELECT u.id_usuario, u.nombre_usuario, u.correo, u.contrasena_hash, u.telefono,
                   u.fecha_registro, u.estado, r.nombre_rol
            FROM usuarios u
            JOIN roles r ON r.id_rol = u.id_rol
            """;

    private final JdbcTemplate jdbc;

    public UsuarioRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<User> listarTodos() {
        return jdbc.query(SELECT + " ORDER BY u.id_usuario", MAPPER);
    }

    public Optional<User> buscarPorId(int id) {
        return jdbc.query(SELECT + " WHERE u.id_usuario = ?", MAPPER, id).stream().findFirst();
    }

    public Optional<User> buscarPorCorreo(String correo) {
        return jdbc.query(SELECT + " WHERE LOWER(u.correo) = LOWER(?)", MAPPER, correo)
                .stream()
                .findFirst();
    }

    public boolean existeCorreo(String correo) {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE LOWER(correo) = LOWER(?)";
        return jdbc.queryForObject(sql, Integer.class, correo) > 0;
    }

    public boolean existeCorreoDeOtroUsuario(String correo, int idUsuario) {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE LOWER(correo) = LOWER(?) AND id_usuario <> ?";
        return jdbc.queryForObject(sql, Integer.class, correo, idUsuario) > 0;
    }

    public boolean existeRol(String rol) {
        String sql = "SELECT COUNT(*) FROM roles WHERE nombre_rol = ? AND estado = 'activo'";
        return jdbc.queryForObject(sql, Integer.class, rol) > 0;
    }

    public boolean tienePerfil(int idUsuario) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1 FROM beneficiarios WHERE id_usuario = ?
                    UNION ALL
                    SELECT 1 FROM comercios WHERE id_usuario = ?
                    UNION ALL
                    SELECT 1 FROM organizaciones WHERE id_usuario = ?
                )
                """;
        return Boolean.TRUE.equals(jdbc.queryForObject(sql, Boolean.class, idUsuario, idUsuario, idUsuario));
    }

    public User crear(String nombre, String correo, String contrasenaHash, String telefono, String estado, String rol) {
        String sql = """
                INSERT INTO usuarios (nombre_usuario, correo, contrasena_hash, telefono, estado, id_rol)
                VALUES (?, ?, ?, ?, ?, (SELECT id_rol FROM roles WHERE nombre_rol = ?))
                RETURNING id_usuario
                """;
        Integer id = jdbc.queryForObject(sql, Integer.class, nombre, correo, contrasenaHash,
                telefono, estado, rol);
        return buscarPorId(id).orElseThrow();
    }

    public boolean actualizar(int id, String nombre, String correo, String contrasenaHash,
                              String telefono, String estado, String rol) {
        String sql = """
                UPDATE usuarios
                SET nombre_usuario = ?, correo = ?, contrasena_hash = COALESCE(?, contrasena_hash),
                    telefono = ?, estado = ?,
                    id_rol = (SELECT id_rol FROM roles WHERE nombre_rol = ?)
                WHERE id_usuario = ?
                """;
        return jdbc.update(sql, nombre, correo, contrasenaHash, telefono, estado, rol, id) > 0;
    }

    public boolean actualizarRol(int id, String rol) {
        return jdbc.update("""
                UPDATE usuarios
                SET id_rol = (SELECT id_rol FROM roles WHERE nombre_rol = ? AND estado = 'activo')
                WHERE id_usuario = ?
                """, rol, id) > 0;
    }

    public boolean eliminar(int id) {
        return jdbc.update("DELETE FROM usuarios WHERE id_usuario = ?", id) > 0;
    }

}
