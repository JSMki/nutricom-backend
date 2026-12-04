package com.example.nutricom.controllers;

import com.example.nutricom.dto.CreateClaimRequest;
import com.example.nutricom.dto.CreateDonationRequest;
import com.example.nutricom.dto.Mensaje;
import com.example.nutricom.dto.UsuarioToken;
import com.example.nutricom.models.Donation;
import com.example.nutricom.models.DonationClaim;
import com.example.nutricom.models.DonationDetail;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/donations")
public class DonationController {

    private final DonationService service;

    public DonationController(DonationService service) {
        this.service = service;
    }

    // ---- Consultas ----

    // Lista de donaciones; con ?estado=disponible solo las que se pueden reclamar
    @GetMapping
    @RequiereRol({Roles.ADMIN, Roles.COMERCIO, Roles.ORGANIZACION})
    public List<Donation> findAll(@RequestParam(required = false) String estado) {
        return service.findAll(estado);
    }

    @GetMapping("/mine")
    @RequiereRol(Roles.COMERCIO)
    public List<Donation> findMine(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.findMine(usuario.id());
    }

    @GetMapping("/received")
    @RequiereRol(Roles.ORGANIZACION)
    public List<Donation> findReceived(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.findReceived(usuario.id());
    }

    @GetMapping("/claims/mine")
    @RequiereRol(Roles.ORGANIZACION)
    public List<DonationClaim> findMyClaims(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.findMyClaims(usuario.id());
    }

    @GetMapping("/{id}")
    @RequiereRol({Roles.ADMIN, Roles.COMERCIO, Roles.ORGANIZACION})
    public Donation findById(@PathVariable int id) {
        return service.findById(id);
    }

    @GetMapping("/{id}/details")
    @RequiereRol({Roles.ADMIN, Roles.COMERCIO, Roles.ORGANIZACION})
    public List<DonationDetail> findDetails(@PathVariable int id) {
        return service.findDetails(id);
    }

    // ---- Comercio ----

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol(Roles.COMERCIO)
    public Donation create(@RequestAttribute("usuario") UsuarioToken usuario,
                           @Valid @RequestBody CreateDonationRequest datos) {
        return service.create(usuario.id(), datos);
    }

    @PutMapping("/{id}")
    @RequiereRol(Roles.COMERCIO)
    public Donation update(@RequestAttribute("usuario") UsuarioToken usuario,
                           @PathVariable int id,
                           @Valid @RequestBody CreateDonationRequest datos) {
        return service.update(usuario.id(), id, datos);
    }

    @DeleteMapping("/{id}")
    @RequiereRol(Roles.COMERCIO)
    public Mensaje delete(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        service.delete(usuario.id(), id);
        return new Mensaje("La donación " + id + " fue eliminada");
    }

    @GetMapping("/{id}/claims")
    @RequiereRol(Roles.COMERCIO)
    public List<DonationClaim> findClaims(@RequestAttribute("usuario") UsuarioToken usuario,
                                          @PathVariable int id) {
        return service.findClaims(usuario.id(), id);
    }

    @PostMapping("/{id}/claims/accept-next")
    @RequiereRol(Roles.COMERCIO)
    public Donation acceptNextClaim(@RequestAttribute("usuario") UsuarioToken usuario,
                                    @PathVariable int id) {
        return service.acceptNextClaim(usuario.id(), id);
    }

    // ---- Organización ----

    // El body es opcional: { "observaciones": "..." }
    @PostMapping("/{id}/claims")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol(Roles.ORGANIZACION)
    public DonationClaim claim(@RequestAttribute("usuario") UsuarioToken usuario,
                               @PathVariable int id,
                               @Valid @RequestBody(required = false) CreateClaimRequest datos) {
        return service.claim(usuario.id(), id, datos);
    }

    @PutMapping("/{id}/receive")
    @RequiereRol(Roles.ORGANIZACION)
    public Donation receive(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        return service.receive(usuario.id(), id);
    }
}