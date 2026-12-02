package com.example.nutricom.services;

import com.example.nutricom.dto.CreateRequestRequest;
import com.example.nutricom.models.Request;
import com.example.nutricom.structures.Queue;
import com.example.nutricom.structures.SinglyLinkedList;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class RequestService {

    // Pending requests: served in arrival order
    private final Queue<Request> pending = new Queue<>();
    // History of already served requests
    private final SinglyLinkedList<Request> served = new SinglyLinkedList<>();
    private int nextId = 1;

    public RequestService() {
        create(new CreateRequestRequest(LocalDate.of(2026, 11, 10), "Familia sin despensa esta semana", 5, "alta"));
        create(new CreateRequestRequest(LocalDate.of(2026, 11, 11), "Apoyo para comedor comunitario", 30, "media"));
        create(new CreateRequestRequest(LocalDate.of(2026, 11, 12), "Frutas y verduras para niños", 4, "baja"));
    }

    public List<Request> listPending() {
        return pending.toList();
    }

    public List<Request> listServed() {
        return served.toList();
    }

    public Optional<Request> findById(int id) {
        Optional<Request> inQueue = pending.toList().stream()
                .filter(r -> r.idSolicitud() == id)
                .findFirst();
        if (inQueue.isPresent()) {
            return inQueue;
        }
        return served.find(r -> r.idSolicitud() == id);
    }

    public Request create(CreateRequestRequest dto) {
        Request request = new Request(
                nextId++,
                dto.fechaSolicitud() == null ? LocalDate.now() : dto.fechaSolicitud(),
                dto.motivo(),
                dto.numeroIntegrantes(),
                dto.prioridad() == null || dto.prioridad().isBlank() ? "media" : dto.prioridad(),
                "pendiente");
        pending.enqueue(request);
        return request;
    }

    // Serves the request that has been waiting the longest
    public Optional<Request> serveNext() {
        Optional<Request> next = pending.dequeue();
        return next.map(r -> {
            Request atendida = new Request(r.idSolicitud(), r.fechaSolicitud(), r.motivo(),
                    r.numeroIntegrantes(), r.prioridad(), "atendida");
            served.insertLast(atendida);
            return atendida;
        });
    }

    // Updates the data of an existing request (pending or served)
    public Optional<Request> update(int id, CreateRequestRequest dto) {
        Optional<Request> found = findById(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }

        Request actual = found.get();
        Request actualizado = new Request(
                actual.idSolicitud(),
                dto.fechaSolicitud() == null ? actual.fechaSolicitud() : dto.fechaSolicitud(),
                dto.motivo(),
                dto.numeroIntegrantes(),
                dto.prioridad() == null || dto.prioridad().isBlank() ? actual.prioridad() : dto.prioridad(),
                actual.estado());
        boolean reemplazado = pending.replaceIf(r -> r.idSolicitud() == id, actualizado)
                || served.replaceIf(r -> r.idSolicitud() == id, actualizado);
        return reemplazado ? Optional.of(actualizado) : Optional.empty();
    }

    // Removes the request from the queue or from the history
    public boolean delete(int id) {
        return pending.removeIf(r -> r.idSolicitud() == id)
                || served.removeIf(r -> r.idSolicitud() == id);
    }
}