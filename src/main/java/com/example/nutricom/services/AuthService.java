package com.example.nutricom.services;

import com.example.nutricom.dto.LoginRequest;
import com.example.nutricom.dto.LoginResponse;
import com.example.nutricom.dto.RegistroRequest;
import com.example.nutricom.dto.UsuarioResponse;
import com.example.nutricom.models.User;
import com.example.nutricom.repositories.BeneficiaryRepository;
import com.example.nutricom.repositories.CommerceRepository;
import com.example.nutricom.repositories.OrganizationRepository;
import com.example.nutricom.repositories.UsuarioRepository;
import com.example.nutricom.security.Roles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Set;

@Service
public class AuthService {

    private static final Set<String> ROLES_REGISTRABLES = Set.of(
            Roles.COMERCIO, Roles.ORGANIZACION, Roles.BENEFICIARIO);

    private final UsuarioRepository usuarios;
    private final JwtService jwt;
    private final BeneficiaryRepository beneficiaries;
    private final CommerceRepository commerces;
    private final OrganizationRepository organizations;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(UsuarioRepository usuarios, JwtService jwt,
                       BeneficiaryRepository beneficiaries, CommerceRepository commerces,
                       OrganizationRepository organizations) {
        this.usuarios = usuarios;
        this.jwt = jwt;
        this.beneficiaries = beneficiaries;
        this.commerces = commerces;
        this.organizations = organizations;
    }

    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        String nombre = request.name().trim();
        String correo = request.email().trim().toLowerCase(Locale.ROOT);
        String password = request.password();
        String rol = request.role() == null || request.role().isBlank()
                ? Roles.POR_DEFECTO
                : request.role().trim().toLowerCase(Locale.ROOT);

        if (!ROLES_REGISTRABLES.contains(rol)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No se puede registrar una cuenta con ese rol");
        }
        if (!usuarios.existeRol(rol)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rol " + rol + " no existe");
        }
        if (usuarios.existeCorreo(correo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese email");
        }

        validarPerfil(request, rol);
        try {
            User nuevo = usuarios.crear(nombre, correo, encoder.encode(password), null, "activo", rol);
            crearPerfilSiSeSolicito(nuevo.idUsuario(), request, rol);
            return UsuarioResponse.de(nuevo);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una cuenta o perfil asociado con esos datos", e);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Revisa los datos del perfil y sus relaciones", e);
        }
    }

    private void validarPerfil(RegistroRequest request, String rol) {
        int perfiles = (request.beneficiario() == null ? 0 : 1)
                + (request.comercio() == null ? 0 : 1)
                + (request.organizacion() == null ? 0 : 1);
        if (perfiles > 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo se puede crear un perfil por registro");
        }
        if (perfiles == 0) {
            return;
        }
        boolean coincide = (Roles.BENEFICIARIO.equals(rol) && request.beneficiario() != null)
                || (Roles.COMERCIO.equals(rol) && request.comercio() != null)
                || (Roles.ORGANIZACION.equals(rol) && request.organizacion() != null);
        if (!coincide) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Los datos del perfil deben corresponder con el rol de la cuenta");
        }
    }

    private void crearPerfilSiSeSolicito(int idUsuario, RegistroRequest request, String rol) {
        if (Roles.BENEFICIARIO.equals(rol) && request.beneficiario() != null) {
            beneficiaries.crearParaUsuario(idUsuario, request.beneficiario());
        } else if (Roles.COMERCIO.equals(rol) && request.comercio() != null) {
            commerces.crear(idUsuario, request.comercio());
        } else if (Roles.ORGANIZACION.equals(rol) && request.organizacion() != null) {
            organizations.crear(idUsuario, request.organizacion());
        }
    }

    public LoginResponse login(LoginRequest request) {
        String correo = request.email().trim().toLowerCase(Locale.ROOT);
        String password = request.password();

        User usuario = usuarios.buscarPorCorreo(correo)
                .filter(u -> encoder.matches(password, u.contrasenaHash()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Email o password incorrectos"));

        if (!usuario.estado().equalsIgnoreCase("activo")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La cuenta está inactiva");
        }

        String rolPedido = request.role();
        if (rolPedido != null && !rolPedido.isBlank()
                && !rolPedido.trim().equalsIgnoreCase(usuario.rol())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Esta cuenta no tiene el rol " + rolPedido.trim());
        }

        return new LoginResponse(jwt.crearToken(usuario), UsuarioResponse.de(usuario));
    }

    public UsuarioResponse yo(int id) {
        return usuarios.buscarPorId(id)
                .map(UsuarioResponse::de)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "La cuenta del token ya no existe"));
    }
}
