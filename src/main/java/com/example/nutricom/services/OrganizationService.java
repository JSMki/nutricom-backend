package com.example.nutricom.services;

import com.example.nutricom.dto.CreateOrganizationRequest;
import com.example.nutricom.models.Organization;
import com.example.nutricom.repositories.OrganizationRepository;
import com.example.nutricom.structures.Queue;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class OrganizationService {

    private static final String PENDIENTE = "pendiente";
    private static final String ACTIVO = "activo";

    private final OrganizationRepository repository;

    public OrganizationService(OrganizationRepository repository) {
        this.repository = repository;
    }

    public List<Organization> listarActivas() {
        return repository.listarPorEstado(ACTIVO);
    }

    public List<Organization> listarTodas() {
        return repository.listarTodas();
    }

    public Organization buscarPorId(int id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La organización " + id + " no existe"));
    }

    // La organización de la cuenta que inició sesión
    public Organization buscarMia(int idUsuario) {
        return repository.buscarPorUsuario(idUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tu cuenta no tiene una organización registrada"));
    }

    public Organization crear(int idUsuario, CreateOrganizationRequest datos) {
        if (repository.buscarPorUsuario(idUsuario).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Tu cuenta ya tiene una organización registrada");
        }
        return repository.crear(idUsuario, datos);
    }

    public Organization actualizarMia(int idUsuario, CreateOrganizationRequest datos) {
        Organization mia = buscarMia(idUsuario);
        repository.actualizar(mia.idOrganizacion(), datos);
        return buscarPorId(mia.idOrganizacion());
    }

    // ---- Validación con la cola (FIFO) ----
    // La base guarda los datos; la cola decide el orden en que se atienden.
    private Queue<Organization> colaDePendientes() {
        Queue<Organization> cola = new Queue<>();
        repository.listarPorEstado(PENDIENTE).forEach(cola::enqueue);
        return cola;
    }

    public List<Organization> listarPendientes() {
        return colaDePendientes().toList();
    }

    public Organization validarSiguiente() {
        Organization siguiente = colaDePendientes().dequeue()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No hay organizaciones pendientes"));
        repository.cambiarEstado(siguiente.idOrganizacion(), ACTIVO);
        return buscarPorId(siguiente.idOrganizacion());
    }

    // Aprobar o rechazar una organización en particular
    public Organization cambiarEstado(int id, String nuevoEstado) {
        Organization organizacion = buscarPorId(id);
        if (!PENDIENTE.equals(organizacion.estado())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Solo se pueden validar organizaciones pendientes");
        }
        repository.cambiarEstado(id, nuevoEstado);
        return buscarPorId(id);
    }
}