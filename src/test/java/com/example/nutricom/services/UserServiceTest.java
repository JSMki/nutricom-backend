package com.example.nutricom.services;

import com.example.nutricom.dto.UpdateUserRequest;
import com.example.nutricom.models.User;
import com.example.nutricom.repositories.UsuarioRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UsuarioRepository usuarios;

    private UserService service;
    private User usuarioActual;

    @BeforeEach
    void setUp() {
        service = new UserService(usuarios);
        usuarioActual = new User(1, "Usuario anterior", "anterior@example.com", "$2a$hash-anterior",
                "111111", LocalDateTime.now(), "activo", "admin");
    }

    private void configureRepository() {
        when(usuarios.buscarPorId(1)).thenReturn(Optional.of(usuarioActual));
        when(usuarios.existeCorreoDeOtroUsuario("nuevo@example.com", 1)).thenReturn(false);
        when(usuarios.existeRol("admin")).thenReturn(true);
    }

    @Test
    void updatesOtherFieldsAndPreservesPasswordWhenPasswordIsOmitted() {
        updateAndVerifyPasswordPreserved(null);
    }

    @Test
    void updatesOtherFieldsAndPreservesPasswordWhenPasswordIsEmpty() {
        updateAndVerifyPasswordPreserved("");
    }

    @Test
    void hashesAndStoresNewPassword() {
        configureRepository();
        String passwordNueva = "clave-nueva-segura";
        service.updateUser(1, request(passwordNueva));

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(usuarios).actualizar(eq(1), eq("Nombre nuevo"), eq("nuevo@example.com"), hashCaptor.capture(),
                eq("222222"), eq("inactivo"), eq("admin"));

        String hashGuardado = hashCaptor.getValue();
        assertTrue(new BCryptPasswordEncoder().matches(passwordNueva, hashGuardado));
        assertNotEquals(passwordNueva, hashGuardado);
    }

    @Test
    void acceptsOnlyEmptyOrSixToSeventyTwoCharacterPasswords() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            assertTrue(validator.validate(request(null)).isEmpty());
            assertTrue(validator.validate(request("")).isEmpty());
            assertFalse(validator.validate(request("12345")).isEmpty());
            assertFalse(validator.validate(request("a".repeat(73))).isEmpty());
        }
    }

    private void updateAndVerifyPasswordPreserved(String password) {
        configureRepository();
        User updated = service.updateUser(1, request(password));

        assertEquals(usuarioActual, updated);
        verify(usuarios).actualizar(eq(1), eq("Nombre nuevo"), eq("nuevo@example.com"), isNull(),
                eq("222222"), eq("inactivo"), eq("admin"));
    }

    private UpdateUserRequest request(String password) {
        return new UpdateUserRequest("Nombre nuevo", "nuevo@example.com", password,
                "222222", "inactivo", "admin");
    }
}
