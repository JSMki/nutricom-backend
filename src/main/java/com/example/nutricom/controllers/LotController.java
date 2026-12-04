package com.example.nutricom.controllers;

import com.example.nutricom.dto.CreateLotRequest;
import com.example.nutricom.dto.Mensaje;
import com.example.nutricom.dto.UsuarioToken;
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

// Lotes de los inventarios del comercio u organización que inició sesión
@RestController
@RequestMapping("/api/lots")
public class LotController {

    private final InventoryService service;

    public LotController(InventoryService service) {
        this.service = service;
    }

    // Todos mis lotes, lo que caduca primero va primero
    @GetMapping("/mine")
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public List<Lot> findMine(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.findMyLots(usuario);
    }

    @GetMapping("/{id}")
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public Lot findById(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        return service.findLot(usuario, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public Lot create(@RequestAttribute("usuario") UsuarioToken usuario,
                      @Valid @RequestBody CreateLotRequest datos) {
        return service.createLot(usuario, datos);
    }

    @PutMapping("/{id}")
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public Lot update(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id,
                      @Valid @RequestBody CreateLotRequest datos) {
        return service.updateLot(usuario, id, datos);
    }

    @DeleteMapping("/{id}")
    @RequiereRol({Roles.COMERCIO, Roles.ORGANIZACION})
    public Mensaje delete(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        service.deleteLot(usuario, id);
        return new Mensaje("El lote " + id + " fue eliminado");
    }
}