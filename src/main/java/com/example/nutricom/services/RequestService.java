package com.example.nutricom.services;

import com.example.nutricom.dto.CreateRequestRequest;
import com.example.nutricom.models.Beneficiary;
import com.example.nutricom.models.Organization;
import com.example.nutricom.models.Request;
import com.example.nutricom.repositories.DeliveryRepository;
import com.example.nutricom.repositories.RequestRepository;
import com.example.nutricom.security.Roles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class RequestService {

    private final RequestRepository requests;
    private final DeliveryRepository deliveries;
    private final BeneficiaryService beneficiaries;
    private final OrganizationService organizations;

    public RequestService(RequestRepository requests, DeliveryRepository deliveries,
                          BeneficiaryService beneficiaries, OrganizationService organizations) {
        this.requests = requests;
        this.deliveries = deliveries;
        this.beneficiaries = beneficiaries;
        this.organizations = organizations;
    }

    public List<Request> listPending() {
        return requests.listarPendientes();
    }

    public List<Request> listServed(int idUsuario, String rol) {
        if (Roles.ADMIN.equals(rol)) {
            return requests.listarAtendidas();
        }
        Organization organization = organizations.buscarMia(idUsuario);
        return requests.listarAtendidasPorOrganizacion(organization.idOrganizacion());
    }

    public List<Request> listMine(int idUsuario) {
        Beneficiary beneficiary = beneficiaries.buscarMio(idUsuario);
        return requests.listarPorBeneficiario(beneficiary.idBeneficiario());
    }

    public Request findById(int idUsuario, String rol, int id) {
        Request request = requests.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La solicitud " + id + " no existe"));
        if (Roles.BENEFICIARIO.equals(rol)
                && request.idBeneficiario() != beneficiaries.buscarIdMio(idUsuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Esta solicitud no pertenece a tu perfil");
        }
        if (Roles.ORGANIZACION.equals(rol)) {
            int idOrganizacion = organizations.buscarMia(idUsuario).idOrganizacion();
            if (request.idOrganizacion() != null && request.idOrganizacion() != idOrganizacion) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Esta solicitud está asignada a otra organización");
            }
        }
        return request;
    }

    @Transactional
    public Request create(int idUsuario, CreateRequestRequest datos) {
        Beneficiary beneficiary = beneficiaries.buscarMio(idUsuario);
        try {
            return requests.crear(beneficiary.idBeneficiario(), beneficiary.numeroIntegrantes(), datos);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Revisa los alimentos: alguno no existe o está repetido", e);
        }
    }

    @Transactional
    public Optional<Request> serveNext(int idUsuario) {
        Organization organization = organizations.buscarMia(idUsuario);
        if (!"activo".equals(organization.estado())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo una organización activa puede asignar solicitudes");
        }
        Optional<Integer> siguiente = requests.bloquearSiguientePendiente();
        if (siguiente.isEmpty()) {
            return Optional.empty();
        }
        int idSolicitud = siguiente.get();
        if (!requests.asignar(idSolicitud, organization.idOrganizacion())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La solicitud ya fue asignada por otra organización");
        }
        try {
            deliveries.crear(idSolicitud, organization.idOrganizacion());
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se pudo crear la entrega para esta solicitud", e);
        }
        return requests.buscarPorId(idSolicitud);
    }

    @Transactional
    public Request update(int idUsuario, String rol, int id, CreateRequestRequest datos) {
        Request current = findById(idUsuario, rol, id);
        requirePending(current);
        try {
            if (!requests.actualizar(id, datos)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Solo se pueden modificar solicitudes pendientes");
            }
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Revisa los alimentos: alguno no existe o está repetido", e);
        }
        return requests.buscarPorId(id).orElseThrow();
    }

    @Transactional
    public void delete(int idUsuario, String rol, int id) {
        Request current = findById(idUsuario, rol, id);
        requirePending(current);
        if (!requests.eliminarPendiente(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden eliminar solicitudes pendientes");
        }
    }

    private void requirePending(Request request) {
        if (!"pendiente".equals(request.estado()) || request.idOrganizacion() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La solicitud ya fue asignada y no se puede modificar");
        }
    }
}
