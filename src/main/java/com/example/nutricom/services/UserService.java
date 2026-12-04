package com.example.nutricom.services;

import com.example.nutricom.dto.CreateUserRequest;
import com.example.nutricom.dto.UpdateUserRequest;
import com.example.nutricom.dto.CambiarRolRequest;
import com.example.nutricom.models.User;
import com.example.nutricom.repositories.UsuarioRepository;
import com.example.nutricom.security.Roles;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class UserService {
    private final UsuarioRepository usuarios;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    public List<User> getAllUsers() {
        return usuarios.listarTodos();
    }

    public Optional<User> getUserById(int id) {
        return usuarios.buscarPorId(id);
    }

    public User createUser(CreateUserRequest request) {
        String correo = normalizarCorreo(request.correo());
        String rol = normalizarRol(request.rol(), Roles.POR_DEFECTO);
        validarCorreoDisponible(correo);
        validarRol(rol);

        try {
            return usuarios.crear(
                    request.nombreUsuario().trim(),
                    correo,
                    encoder.encode(request.password()),
                    request.telefono(),
                    request.estado().trim().toLowerCase(Locale.ROOT),
                    rol);
        } catch (DuplicateKeyException e) {
            throw correoDuplicado(e);
        }
    }

    public User updateUser(int id, UpdateUserRequest request) {
        if (usuarios.buscarPorId(id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
        }

        String correo = normalizarCorreo(request.correo());
        validarCorreoDisponibleParaOtro(correo, id);
        User usuarioActual = usuarios.buscarPorId(id).orElseThrow();
        String rol = normalizarRol(request.rol(), usuarioActual.rol());
        validarRol(rol);

        String contrasenaHash = request.password() == null || request.password().isEmpty()
                ? null
                : encoder.encode(request.password());

        try {
            usuarios.actualizar(id, request.nombreUsuario().trim(), correo, contrasenaHash,
                    request.telefono(), request.estado().trim().toLowerCase(Locale.ROOT), rol);
        } catch (DuplicateKeyException e) {
            throw correoDuplicado(e);
        }
        return usuarios.buscarPorId(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    public User assignRole(int id, CambiarRolRequest request) {
        User usuario = usuarios.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        String rol = normalizarRol(request.rol(), usuario.rol());
        validarRol(rol);
        if (usuarios.tienePerfil(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede cambiar el rol porque el usuario ya tiene un perfil asociado");
        }
        usuarios.actualizarRol(id, rol);
        return usuarios.buscarPorId(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    public boolean deleteUser(int id) {
        try {
            return usuarios.eliminar(id);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar el usuario porque tiene registros relacionados", e);
        }
    }

    private String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizarRol(String rol, String rolPredeterminado) {
        return rol == null || rol.isBlank()
                ? rolPredeterminado
                : rol.trim().toLowerCase(Locale.ROOT);
    }

    private void validarCorreoDisponible(String correo) {
        if (usuarios.existeCorreo(correo)) {
            throw correoDuplicado(null);
        }
    }

    private void validarCorreoDisponibleParaOtro(String correo, int idUsuario) {
        if (usuarios.existeCorreoDeOtroUsuario(correo, idUsuario)) {
            throw correoDuplicado(null);
        }
    }

    private void validarRol(String rol) {
        if (!usuarios.existeRol(rol)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rol " + rol + " no existe o está inactivo");
        }
    }

    private ResponseStatusException correoDuplicado(Exception causa) {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese email", causa);
    }
}