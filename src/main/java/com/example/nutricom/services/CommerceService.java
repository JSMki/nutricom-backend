package com.example.nutricom.services;

import com.example.nutricom.dto.CreateCommerceRequest;
import com.example.nutricom.models.Commerce;
import com.example.nutricom.repositories.CommerceRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CommerceService {

    private final CommerceRepository repository;

    public CommerceService(CommerceRepository repository) {
        this.repository = repository;
    }

    public List<Commerce> findAll() {
        return repository.listarTodos();
    }

    public Commerce findById(int id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El comercio " + id + " no existe"));
    }

    // El comercio de la cuenta que inició sesión
    public Commerce findMine(int idUsuario) {
        return repository.buscarPorUsuario(idUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tu cuenta no tiene un comercio registrado"));
    }

    public Commerce create(int idUsuario, CreateCommerceRequest datos) {
        if (repository.buscarPorUsuario(idUsuario).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Tu cuenta ya tiene un comercio registrado");
        }
        return repository.crear(idUsuario, datos);
    }

    public Commerce updateMine(int idUsuario, CreateCommerceRequest datos) {
        Commerce mio = findMine(idUsuario);
        repository.actualizar(mio.idComercio(), datos);
        return findById(mio.idComercio());
    }

    public void delete(int id) {
        findById(id); // 404 si no existe
        try {
            repository.eliminar(id);
        } catch (DataIntegrityViolationException e) {
            // La base no deja borrar un comercio que ya tiene donaciones (llave foránea)
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "No se puede eliminar un comercio que ya tiene donaciones");
        }
    }
}