package com.example.nutricom.services;

import com.example.nutricom.dto.CreateInventoryRequest;
import com.example.nutricom.dto.CreateLotRequest;
import com.example.nutricom.dto.UsuarioToken;
import com.example.nutricom.models.Inventory;
import com.example.nutricom.models.InventoryOwner;
import com.example.nutricom.models.Lot;
import com.example.nutricom.repositories.InventoryRepository;
import com.example.nutricom.repositories.LotRepository;
import com.example.nutricom.security.Roles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
public class InventoryService {

    private static final String DISPONIBLE = "disponible";

    private final InventoryRepository inventories;
    private final LotRepository lots;
    private final CommerceService commerces;
    private final OrganizationService organizations;

    public InventoryService(InventoryRepository inventories, LotRepository lots,
                            CommerceService commerces, OrganizationService organizations) {
        this.inventories = inventories;
        this.lots = lots;
        this.commerces = commerces;
        this.organizations = organizations;
    }

    // ---- Inventarios ----

    public List<Inventory> findMine(UsuarioToken usuario) {
        return inventories.listarDelDueno(dueno(usuario));
    }

    public Inventory findById(UsuarioToken usuario, int id) {
        Inventory inventario = inventories.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El inventario " + id + " no existe"));
        exigirDueno(inventario, dueno(usuario));
        return inventario;
    }

    public List<Lot> findLotsOf(UsuarioToken usuario, int id) {
        findById(usuario, id); // 404 o 403
        return lots.listarPorInventario(id);
    }

    public Inventory create(UsuarioToken usuario, CreateInventoryRequest datos) {
        InventoryOwner dueno = dueno(usuario);
        validarAlimento(dueno, datos.idAlimento(), 0);
        String estado = datos.estado() == null ? DISPONIBLE : datos.estado();
        return inventories.crear(dueno, datos.idAlimento(), estado);
    }

    public Inventory update(UsuarioToken usuario, int id, CreateInventoryRequest datos) {
        Inventory actual = findById(usuario, id);
        validarAlimento(dueno(usuario), datos.idAlimento(), id);
        String estado = datos.estado() == null ? actual.estado() : datos.estado();
        inventories.actualizar(id, datos.idAlimento(), estado);
        return findById(usuario, id);
    }

    public void delete(UsuarioToken usuario, int id) {
        findById(usuario, id);
        try {
            inventories.eliminar(id);
        } catch (DataIntegrityViolationException e) {
            // Llave foránea: lotes.id_inventario
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar un inventario que tiene lotes; elimina primero sus lotes");
        }
    }

    // ---- Lotes ----

    public List<Lot> findMyLots(UsuarioToken usuario) {
        return lots.listarDelDueno(dueno(usuario));
    }

    public Lot findLot(UsuarioToken usuario, int id) {
        Lot lote = lots.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El lote " + id + " no existe"));
        findById(usuario, lote.idInventario()); // 403 si el inventario no es suyo
        return lote;
    }

    // @Transactional: el lote y la nueva cantidad del inventario se guardan juntos
    @Transactional
    public Lot createLot(UsuarioToken usuario, CreateLotRequest datos) {
        findById(usuario, datos.idInventario()); // el inventario existe y es suyo
        BigDecimal cantidadActual = validarLote(datos);
        String numero = numeroLote(datos, 0);
        Lot lote = lots.crear(datos, numero, cantidadActual);
        inventories.recalcularCantidad(datos.idInventario());
        return lote;
    }

    @Transactional
    public Lot updateLot(UsuarioToken usuario, int id, CreateLotRequest datos) {
        Lot actual = findLot(usuario, id);
        findById(usuario, datos.idInventario()); // si lo cambia de inventario, el nuevo también es suyo
        BigDecimal cantidadActual = validarLote(datos);
        String numero = numeroLote(datos, id);
        lots.actualizar(id, datos, numero, cantidadActual);
        inventories.recalcularCantidad(datos.idInventario());
        if (actual.idInventario() != datos.idInventario()) {
            inventories.recalcularCantidad(actual.idInventario());
        }
        return findLot(usuario, id);
    }

    @Transactional
    public void deleteLot(UsuarioToken usuario, int id) {
        Lot lote = findLot(usuario, id);
        try {
            lots.eliminar(id);
        } catch (DataIntegrityViolationException e) {
            // Llave foránea: detalle_donaciones.id_lote
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar un lote que ya está en una donación");
        }
        inventories.recalcularCantidad(lote.idInventario());
    }

    // ---- Ayudantes ----

    // El dueño sale del token: el comercio o la organización de la cuenta
    private InventoryOwner dueno(UsuarioToken usuario) {
        if (Roles.COMERCIO.equals(usuario.role())) {
            return new InventoryOwner(commerces.findMine(usuario.id()).idComercio(), null);
        }
        return new InventoryOwner(null, organizations.buscarMia(usuario.id()).idOrganizacion());
    }

    private void exigirDueno(Inventory inventario, InventoryOwner dueno) {
        boolean esSuyo = Objects.equals(inventario.idComercio(), dueno.idComercio())
                && Objects.equals(inventario.idOrganizacion(), dueno.idOrganizacion());
        if (!esSuyo) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Este inventario no es tuyo");
        }
    }

    private void validarAlimento(InventoryOwner dueno, int idAlimento, int idExcluir) {
        if (!inventories.existeAlimento(idAlimento)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El alimento " + idAlimento + " no existe");
        }
        if (inventories.existeDelDueno(dueno, idAlimento, idExcluir)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ya tienes un inventario de ese alimento");
        }
    }

    // Reglas del lote; regresa la cantidad actual (si no la mandan, es la inicial)
    private BigDecimal validarLote(CreateLotRequest datos) {
        BigDecimal actual = datos.cantidadActual() == null ? datos.cantidadInicial() : datos.cantidadActual();
        if (actual.compareTo(datos.cantidadInicial()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La cantidad actual no puede ser mayor a la inicial");
        }
        if (datos.fechaCaducidad() != null && datos.fechaConsumoPref() != null
                && datos.fechaConsumoPref().isAfter(datos.fechaCaducidad())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fecha de consumo preferente no puede ser después de la caducidad");
        }
        return actual;
    }

    // Si no mandan número, se genera L-001, L-002... sin repetir dentro del inventario
    private String numeroLote(CreateLotRequest datos, int idExcluir) {
        if (datos.numeroLote() != null && !datos.numeroLote().isBlank()) {
            if (lots.existeNumero(datos.idInventario(), datos.numeroLote(), idExcluir)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Ya existe el lote " + datos.numeroLote() + " en ese inventario");
            }
            return datos.numeroLote();
        }
        int siguiente = lots.contarPorInventario(datos.idInventario()) + 1;
        String numero = String.format("L-%03d", siguiente);
        while (lots.existeNumero(datos.idInventario(), numero, idExcluir)) {
            siguiente++;
            numero = String.format("L-%03d", siguiente);
        }
        return numero;
    }
}