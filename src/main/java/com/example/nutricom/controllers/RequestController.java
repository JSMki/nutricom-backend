package com.example.nutricom.controllers;

import com.example.nutricom.dto.CreateRequestRequest;
import com.example.nutricom.dto.Mensaje;
import com.example.nutricom.dto.UsuarioToken;
import com.example.nutricom.models.Request;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
import com.example.nutricom.services.RequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
import java.util.Map;

@RestController
@RequestMapping("/api/requests")
public class RequestController {

    private final RequestService service;

    public RequestController(RequestService service) {
        this.service = service;
    }

    @GetMapping
    @RequiereRol({Roles.ADMIN, Roles.ORGANIZACION})
    public List<Request> listPending() {
        return service.listPending();
    }

    @GetMapping("/mine")
    @RequiereRol(Roles.BENEFICIARIO)
    public List<Request> listMine(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.listMine(usuario.id());
    }

    @GetMapping("/served")
    @RequiereRol({Roles.ADMIN, Roles.ORGANIZACION})
    public List<Request> listServed(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.listServed(usuario.id(), usuario.role());
    }

    @GetMapping("/{id}")
    @RequiereRol({Roles.ADMIN, Roles.ORGANIZACION, Roles.BENEFICIARIO})
    public Request findById(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        return service.findById(usuario.id(), usuario.role(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol(Roles.BENEFICIARIO)
    public Request create(@RequestAttribute("usuario") UsuarioToken usuario,
                          @Valid @RequestBody CreateRequestRequest datos) {
        return service.create(usuario.id(), datos);
    }

    @PostMapping("/serve")
    @RequiereRol(Roles.ORGANIZACION)
    public ResponseEntity<?> serveNext(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.serveNext(usuario.id())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "No hay solicitudes pendientes")));
    }

    @PutMapping("/{id}")
    @RequiereRol({Roles.ADMIN, Roles.BENEFICIARIO})
    public Request update(@RequestAttribute("usuario") UsuarioToken usuario,
                         @PathVariable int id,
                         @Valid @RequestBody CreateRequestRequest datos) {
        return service.update(usuario.id(), usuario.role(), id, datos);
    }

    @DeleteMapping("/{id}")
    @RequiereRol({Roles.ADMIN, Roles.BENEFICIARIO})
    public Mensaje delete(@RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        service.delete(usuario.id(), usuario.role(), id);
        return new Mensaje("La solicitud " + id + " fue eliminada");
    }
}
