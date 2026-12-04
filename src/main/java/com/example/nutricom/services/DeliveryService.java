package com.example.nutricom.services;

import com.example.nutricom.dto.UpdateDeliveryRequest;
import com.example.nutricom.models.Delivery;
import com.example.nutricom.models.Organization;
import com.example.nutricom.repositories.DeliveryRepository;
import com.example.nutricom.repositories.RequestRepository;
import com.example.nutricom.security.Roles;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DeliveryService {

    private final DeliveryRepository deliveries;
    private final RequestRepository requests;
    private final OrganizationService organizations;

    public DeliveryService(DeliveryRepository deliveries, RequestRepository requests,
                           OrganizationService organizations) {
        this.deliveries = deliveries;
        this.requests = requests;
        this.organizations = organizations;
    }

    public List<Delivery> listAll() {
        return deliveries.listarTodas();
    }

    public List<Delivery> listMine(int idUsuario) {
        Organization organization = organizations.buscarMia(idUsuario);
        return deliveries.listarPorOrganizacion(organization.idOrganizacion());
    }

    public Delivery findById(int idUsuario, String rol, int id) {
        Delivery delivery = deliveries.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La entrega " + id + " no existe"));
        verificarPropiedad(delivery, idUsuario, rol);
        return delivery;
    }

    @Transactional
    public Delivery update(int idUsuario, String rol, int id, UpdateDeliveryRequest datos) {
        Delivery delivery = findById(idUsuario, rol, id);
        exigirPendiente(delivery);
        if (!deliveries.actualizar(id, datos)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La entrega ya no está pendiente");
        }
        return findById(idUsuario, rol, id);
    }

    @Transactional
    public Delivery complete(int idUsuario, String rol, int id) {
        Delivery delivery = findById(idUsuario, rol, id);
        exigirPendiente(delivery);
        if (!deliveries.marcarEntregada(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La entrega ya no está pendiente");
        }
        requests.marcarAtendida(delivery.idSolicitud());
        return findById(idUsuario, rol, id);
    }

    private void verificarPropiedad(Delivery delivery, int idUsuario, String rol) {
        if (!Roles.ADMIN.equals(rol)) {
            int idOrganizacion = organizations.buscarMia(idUsuario).idOrganizacion();
            if (delivery.idOrganizacion() != idOrganizacion) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Esta entrega no pertenece a tu organización");
            }
        }
    }

    private void exigirPendiente(Delivery delivery) {
        if (!"pendiente".equals(delivery.estado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden modificar entregas pendientes");
        }
    }
}
