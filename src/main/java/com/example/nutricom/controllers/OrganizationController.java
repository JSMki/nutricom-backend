package com.example.nutricom.controllers;

import com.example.nutricom.dto.CambiarEstadoRequest;
import com.example.nutricom.dto.CreateOrganizationRequest;
import com.example.nutricom.dto.UsuarioToken;
import com.example.nutricom.models.Organization;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
import com.example.nutricom.services.OrganizationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/organizaciones")
public class OrganizationController {

    private final OrganizationService service;

    public OrganizationController(OrganizationService service) {
        this.service = service;
    }

    // Organizaciones activas: cualquier cuenta con sesión
    @GetMapping
    public List<Organization> listar() {
        return service.listarActivas();
    }

    @GetMapping("/todas")
    @RequiereRol(Roles.ADMIN)
    public List<Organization> listarTodas() {
        return service.listarTodas();
    }

    @GetMapping("/pendientes")
    @RequiereRol(Roles.ADMIN)
    public List<Organization> pendientes() {
        return service.listarPendientes();
    }

    @PostMapping("/validar")
    @RequiereRol(Roles.ADMIN)
    public Organization validar() {
        return service.validarSiguiente();
    }

    @PutMapping("/{id}/estado")
    @RequiereRol(Roles.ADMIN)
    public Organization cambiarEstado(@PathVariable int id, @Valid @RequestBody CambiarEstadoRequest datos) {
        return service.cambiarEstado(id, datos.estado());
    }

    @GetMapping("/mia")
    @RequiereRol(Roles.ORGANIZACION)
    public Organization mia(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.buscarMia(usuario.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol(Roles.ORGANIZACION)
    public Organization crear(@RequestAttribute("usuario") UsuarioToken usuario,
                              @Valid @RequestBody CreateOrganizationRequest datos) {
        return service.crear(usuario.id(), datos);
    }

    @PutMapping("/mia")
    @RequiereRol(Roles.ORGANIZACION)
    public Organization actualizarMia(@RequestAttribute("usuario") UsuarioToken usuario,
                                      @Valid @RequestBody CreateOrganizationRequest datos) {
        return service.actualizarMia(usuario.id(), datos);
    }

    @GetMapping("/{id}")
    public Organization buscar(@PathVariable int id) {
        return service.buscarPorId(id);
    }
}