package com.example.nutricom.controllers;

import com.example.nutricom.dto.CambiarRolRequest;
import com.example.nutricom.dto.CreateUserRequest;
import com.example.nutricom.dto.UpdateUserRequest;
import com.example.nutricom.models.User;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
import com.example.nutricom.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UserController {
    public record ApiMessage(String mensaje) {
    }

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    @RequiereRol(Roles.ADMIN)
    public List<User> listar() {
        return service.getAllUsers();
    }

    @GetMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public ResponseEntity<?> buscar(@PathVariable int id) {
        return service.getUserById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(404).body(new ApiMessage("Usuario no encontrado")));
    }

    @PostMapping
    @RequiereRol(Roles.ADMIN)
    public ResponseEntity<User> crear(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(201).body(service.createUser(request));
    }

    @PutMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public ResponseEntity<User> actualizar(@PathVariable int id, @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(service.updateUser(id, request));
    }

    @PatchMapping("/{id}/rol")
    @RequiereRol(Roles.ADMIN)
    public ResponseEntity<User> asignarRol(@PathVariable int id,
                                           @Valid @RequestBody CambiarRolRequest request) {
        return ResponseEntity.ok(service.assignRole(id, request));
    }

    @DeleteMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public ResponseEntity<ApiMessage> eliminar(@PathVariable int id) {
        if (service.deleteUser(id)) {
            return ResponseEntity.ok(new ApiMessage("Usuario eliminado correctamente"));
        }
        return ResponseEntity.status(404).body(new ApiMessage("Usuario no encontrado"));
    }
}