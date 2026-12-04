package com.example.nutricom.controllers;

import com.example.nutricom.dto.CreateInventoryRequest;
import com.example.nutricom.dto.Mensaje;
import com.example.nutricom.dto.UsuarioToken;
import com.example.nutricom.models.Inventory;
import com.example.nutricom.models.Lot;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
import com.example.nutricom.services.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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

// Inventarios de un comercio o de una organización; el dueño sale del token
@RestController
@RequestMapping("/api/inventories")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping("/mine")
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public List<Inventory> findMine(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.findMine(usuario);
    }

    @GetMapping("/{id}")
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public Inventory findById(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        return service.findById(usuario, id);
    }

    @GetMapping("/{id}/lots")
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public List<Lot> findLots(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        return service.findLotsOf(usuario, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public Inventory create(@RequestAttribute("usuario") UsuarioToken usuario,
                            @Valid @RequestBody CreateInventoryRequest datos) {
        return service.create(usuario, datos);
    }

    @PutMapping("/{id}")
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public Inventory update(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id,
                            @Valid @RequestBody CreateInventoryRequest datos) {
        return service.update(usuario, id, datos);
    }

    @DeleteMapping("/{id}")
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public Mensaje delete(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        service.delete(usuario, id);
        return new Mensaje("El inventario " + id + " fue eliminado");
    }
}