package com.example.nutricom.controllers;

import com.example.nutricom.dto.UpdateDeliveryRequest;
import com.example.nutricom.dto.UsuarioToken;
import com.example.nutricom.models.Delivery;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
import com.example.nutricom.services.DeliveryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    private final DeliveryService service;

    public DeliveryController(DeliveryService service) {
        this.service = service;
    }

    @GetMapping
    @RequiereRol(Roles.ADMIN)
    public List<Delivery> listAll() {
        return service.listAll();
    }

    @GetMapping("/mine")
    @RequiereRol(Roles.ORGANIZACION)
    public List<Delivery> listMine(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.listMine(usuario.id());
    }

    @GetMapping("/{id}")
    @RequiereRol({Roles.ADMIN, Roles.ORGANIZACION})
    public Delivery findById(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        return service.findById(usuario.id(), usuario.role(), id);
    }

    @PutMapping("/{id}")
    @RequiereRol({Roles.ADMIN, Roles.ORGANIZACION})
    public Delivery update(@RequestAttribute("usuario") UsuarioToken usuario,
                          @PathVariable int id,
                          @Valid @RequestBody UpdateDeliveryRequest datos) {
        return service.update(usuario.id(), usuario.role(), id, datos);
    }

    @PostMapping("/{id}/complete")
    @RequiereRol({Roles.ADMIN, Roles.ORGANIZACION})
    public Delivery complete(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        return service.complete(usuario.id(), usuario.role(), id);
    }
}
