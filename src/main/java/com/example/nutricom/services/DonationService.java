package com.example.nutricom.services;

import com.example.nutricom.dto.CreateClaimRequest;
import com.example.nutricom.dto.CreateDonationRequest;
import com.example.nutricom.dto.DonationItemRequest;
import com.example.nutricom.models.Commerce;
import com.example.nutricom.models.Donation;
import com.example.nutricom.models.DonationClaim;
import com.example.nutricom.models.DonationDetail;
import com.example.nutricom.models.Organization;
import com.example.nutricom.repositories.ClaimRepository;
import com.example.nutricom.repositories.DonationRepository;
import com.example.nutricom.structures.Queue;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class DonationService {

    // Ciclo de vida de una donación: disponible -> asignada -> entregada
    private static final String DISPONIBLE = "disponible";
    private static final String ASIGNADA = "asignada";
    private static final String ENTREGADA = "entregada";

    private static final String SOLICITADO = "solicitado";
    private static final String ACEPTADO = "aceptado";
    private static final String ORGANIZACION_ACTIVA = "activo";

    private final DonationRepository repository;
    private final ClaimRepository claims;
    private final CommerceService commerces;
    private final OrganizationService organizations;

    public DonationService(DonationRepository repository, ClaimRepository claims,
                           CommerceService commerces, OrganizationService organizations) {
        this.repository = repository;
        this.claims = claims;
        this.commerces = commerces;
        this.organizations = organizations;
    }

    // ---- Consultas ----

    public List<Donation> findAll(String estado) {
        if (estado == null || estado.isBlank()) {
            return repository.listarTodas();
        }
        return repository.listarPorEstado(estado);
    }

    public Donation findById(int id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La donación " + id + " no existe"));
    }

    public List<DonationDetail> findDetails(int id) {
        findById(id); // 404 si no existe
        return repository.listarDetalles(id);
    }

    public List<Donation> findByCommerce(int idComercio) {
        commerces.findById(idComercio); // 404 si el comercio no existe
        return repository.listarPorComercio(idComercio);
    }

    // Las donaciones del comercio que inició sesión
    public List<Donation> findMine(int idUsuario) {
        Commerce comercio = commerces.findMine(idUsuario);
        return repository.listarPorComercio(comercio.idComercio());
    }

    // Las donaciones que se le asignaron a la organización que inició sesión
    public List<Donation> findReceived(int idUsuario) {
        Organization organizacion = organizations.buscarMia(idUsuario);
        return repository.listarRecibidas(organizacion.idOrganizacion());
    }

    // ---- Comercio: crear, editar y eliminar ----
    // @Transactional: la donación y sus detalles se guardan juntos.
    // Si falla un detalle, se deshace todo y no queda una donación a medias.

    @Transactional
    public Donation create(int idUsuario, CreateDonationRequest datos) {
        Commerce comercio = commerces.findMine(idUsuario);
        int id = repository.crear(comercio.idComercio(), datos.observaciones(), total(datos));
        guardarDetalles(id, datos);
        return findById(id);
    }

    @Transactional
    public Donation update(int idUsuario, int id, CreateDonationRequest datos) {
        Donation donacion = findOwned(idUsuario, id);
        exigirEstado(donacion, DISPONIBLE, "Solo se pueden editar donaciones disponibles");
        repository.actualizar(id, datos.observaciones(), total(datos));
        repository.borrarDetalles(id);
        guardarDetalles(id, datos);
        return findById(id);
    }

    @Transactional
    public void delete(int idUsuario, int id) {
        Donation donacion = findOwned(idUsuario, id);
        exigirEstado(donacion, DISPONIBLE, "Solo se pueden eliminar donaciones disponibles");
        // Primero las tablas hijas, luego la donación (por las llaves foráneas)
        claims.eliminarPorDonacion(id);
        repository.borrarDetalles(id);
        repository.eliminar(id);
    }

    // ---- Reclamos ----

    public DonationClaim claim(int idUsuario, int id, CreateClaimRequest datos) {
        Organization organizacion = organizations.buscarMia(idUsuario);
        if (!ORGANIZACION_ACTIVA.equals(organizacion.estado())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Tu organización todavía no ha sido validada");
        }
        Donation donacion = findById(id);
        exigirEstado(donacion, DISPONIBLE, "Esta donación ya no está disponible");
        if (claims.existe(id, organizacion.idOrganizacion())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Tu organización ya reclamó esta donación");
        }
        String observaciones = datos == null ? null : datos.observaciones();
        return claims.crear(id, organizacion.idOrganizacion(), observaciones);
    }

    // El comercio ve quién ha reclamado su donación, en orden de llegada
    public List<DonationClaim> findClaims(int idUsuario, int id) {
        findOwned(idUsuario, id);
        return claims.listarPorDonacion(id);
    }

    public List<DonationClaim> findMyClaims(int idUsuario) {
        Organization organizacion = organizations.buscarMia(idUsuario);
        return claims.listarPorOrganizacion(organizacion.idOrganizacion());
    }

    // ---- Asignación con la cola (FIFO) ----
    // La base guarda los reclamos; la cola decide a quién le toca:
    // a la primera organización que la reclamó.
    @Transactional
    public Donation acceptNextClaim(int idUsuario, int id) {
        Donation donacion = findOwned(idUsuario, id);
        exigirEstado(donacion, DISPONIBLE, "Esta donación ya fue asignada");

        Queue<DonationClaim> cola = new Queue<>();
        claims.listarPorDonacionYEstado(id, SOLICITADO).forEach(cola::enqueue);

        DonationClaim siguiente = cola.dequeue()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Esta donación no tiene reclamos pendientes"));

        claims.cambiarEstado(siguiente.idReclamo(), ACEPTADO);
        claims.rechazarPendientes(id); // los que seguían en la cola
        repository.cambiarEstado(id, ASIGNADA);
        return findById(id);
    }

    // La organización confirma que ya recogió la donación
    @Transactional
    public Donation receive(int idUsuario, int id) {
        Organization organizacion = organizations.buscarMia(idUsuario);
        Donation donacion = findById(id);
        if (donacion.idOrganizacion() == null || donacion.idOrganizacion() != organizacion.idOrganizacion()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Esta donación no fue asignada a tu organización");
        }
        exigirEstado(donacion, ASIGNADA, "Solo se pueden recibir donaciones asignadas");
        repository.marcarRecibida(id);
        repository.cambiarEstado(id, ENTREGADA);
        return findById(id);
    }

    // ---- Ayudantes ----

    // La donación existe (404) y es del comercio que inició sesión (403)
    private Donation findOwned(int idUsuario, int id) {
        Donation donacion = findById(id);
        Commerce comercio = commerces.findMine(idUsuario);
        if (donacion.idComercio() != comercio.idComercio()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Esta donación no es de tu comercio");
        }
        return donacion;
    }

    private void exigirEstado(Donation donacion, String estado, String mensaje) {
        if (!estado.equals(donacion.estado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
        }
    }

    // cantidad_total = suma de las cantidades de los detalles
    private BigDecimal total(CreateDonationRequest datos) {
        return datos.detalles().stream()
                .map(DonationItemRequest::cantidad)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void guardarDetalles(int idDonacion, CreateDonationRequest datos) {
        try {
            for (DonationItemRequest item : datos.detalles()) {
                repository.agregarDetalle(idDonacion, item);
            }
        } catch (DataIntegrityViolationException e) {
            // Llave foránea (el alimento no existe) o llave primaria (alimento repetido)
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Revisa los alimentos: alguno no existe o está repetido");
        }
    }
}
