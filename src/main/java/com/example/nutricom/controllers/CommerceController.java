package com.example.nutricom.controllers;

import com.example.nutricom.dto.CreateCommerceRequest;
import com.example.nutricom.dto.Mensaje;
import com.example.nutricom.dto.UsuarioToken;
import com.example.nutricom.models.Commerce;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
import com.example.nutricom.services.CommerceService;
import com.example.nutricom.models.Donation;
import com.example.nutricom.services.DonationService;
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

@RestController
@RequestMapping("/api/commerces")
public class CommerceController {

    private final CommerceService service;
    private final DonationService donationService;

    public CommerceController(CommerceService service, DonationService donationService) {
        this.service = service;
        this.donationService = donationService;
    }

    // Lista de comercios: cualquier cuenta con sesión
    @GetMapping
    public List<Commerce> findAll() {
        return service.findAll();
    }

    @GetMapping("/mine")
    @RequiereRol(Roles.COMERCIO)
    public Commerce findMine(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.findMine(usuario.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol(Roles.COMERCIO)
    public Commerce create(@RequestAttribute("usuario") UsuarioToken usuario,
                           @Valid @RequestBody CreateCommerceRequest datos) {
        return service.create(usuario.id(), datos);
    }

    @PutMapping("/mine")
    @RequiereRol(Roles.COMERCIO)
    public Commerce updateMine(@RequestAttribute("usuario") UsuarioToken usuario,
                               @Valid @RequestBody CreateCommerceRequest datos) {
        return service.updateMine(usuario.id(), datos);
    }

    @GetMapping("/{id}")
    public Commerce findById(@PathVariable int id) {
        return service.findById(id);
    }

    @GetMapping("/{id}/donations")
    public List<Donation> findDonations(@PathVariable int id) {
        return donationService.findByCommerce(id);
    }

    @DeleteMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public Mensaje delete(@PathVariable int id) {
        service.delete(id);
        return new Mensaje("El comercio " + id + " fue eliminado");
    }
}
