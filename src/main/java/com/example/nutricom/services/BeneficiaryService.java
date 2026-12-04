package com.example.nutricom.services;

import com.example.nutricom.dto.CreateBeneficiaryRequest;
import com.example.nutricom.models.Beneficiary;
import com.example.nutricom.models.Organization;
import com.example.nutricom.repositories.BeneficiaryRepository;
import com.example.nutricom.repositories.OrganizationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaries;
    private final OrganizationRepository organizations;

    public BeneficiaryService(BeneficiaryRepository beneficiaries, OrganizationRepository organizations) {
        this.beneficiaries = beneficiaries;
        this.organizations = organizations;
    }

    public List<Beneficiary> listarTodos() {
        return beneficiaries.listarTodos();
    }

    public Beneficiary buscarPorId(int id) {
        return beneficiaries.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El beneficiario " + id + " no existe"));
    }

    public Beneficiary buscarMio(int idUsuario) {
        return beneficiaries.buscarPorUsuario(idUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tu cuenta no tiene un perfil de beneficiario"));
    }

    public int buscarIdMio(int idUsuario) {
        return buscarMio(idUsuario).idBeneficiario();
    }

    public int buscarIdDeMiOrganizacion(int idUsuario, int idBeneficiario) {
        int idOrganizacion = buscarOrganizacion(idUsuario).idOrganizacion();
        Beneficiary beneficiary = buscarPorId(idBeneficiario);
        if (!Integer.valueOf(idOrganizacion).equals(beneficiary.idOrganizacion())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "El beneficiario no está registrado por tu organización");
        }
        return idBeneficiario;
    }

    public List<Beneficiary> listarDeMiOrganizacion(int idUsuario) {
        return beneficiaries.listarPorOrganizacion(buscarOrganizacion(idUsuario).idOrganizacion());
    }

    public Beneficiary crearParaMiCuenta(int idUsuario, CreateBeneficiaryRequest datos) {
        if (beneficiaries.buscarPorUsuario(idUsuario).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Tu cuenta ya tiene un perfil de beneficiario");
        }
        validarColonia(datos.idColonia());
        try {
            return beneficiaries.crearParaUsuario(idUsuario, datos);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Tu cuenta ya tiene un perfil de beneficiario", e);
        }
    }

    public Beneficiary registrarPorMiOrganizacion(int idUsuario, CreateBeneficiaryRequest datos) {
        if (datos.nombre() == null || datos.nombre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El nombre del beneficiario es obligatorio");
        }
        validarColonia(datos.idColonia());
        Organization organizacion = buscarOrganizacion(idUsuario);
        try {
            return beneficiaries.crearRegistradoPorOrganizacion(organizacion.idOrganizacion(), datos);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se pudo registrar el beneficiario por una relación inválida", e);
        }
    }

    public Beneficiary actualizarMio(int idUsuario, CreateBeneficiaryRequest datos) {
        Beneficiary mio = buscarMio(idUsuario);
        validarColonia(datos.idColonia());
        beneficiaries.actualizar(mio.idBeneficiario(), datos);
        return buscarPorId(mio.idBeneficiario());
    }

    public Beneficiary actualizarDeMiOrganizacion(int idUsuario, int idBeneficiario,
                                                  CreateBeneficiaryRequest datos) {
        int idOrganizacion = buscarOrganizacion(idUsuario).idOrganizacion();
        Beneficiary beneficiario = buscarPorId(idBeneficiario);
        if (!Integer.valueOf(idOrganizacion).equals(beneficiario.idOrganizacion())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "El beneficiario no está registrado por tu organización");
        }
        validarNombreParaRegistro(beneficiario, datos);
        validarColonia(datos.idColonia());
        beneficiaries.actualizar(idBeneficiario, datos);
        return buscarPorId(idBeneficiario);
    }

    public Beneficiary actualizar(int id, CreateBeneficiaryRequest datos) {
        Beneficiary beneficiario = buscarPorId(id);
        validarNombreParaRegistro(beneficiario, datos);
        validarColonia(datos.idColonia());
        beneficiaries.actualizar(id, datos);
        return buscarPorId(id);
    }

    public void eliminar(int id) {
        buscarPorId(id);
        try {
            beneficiaries.eliminar(id);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar el beneficiario porque tiene solicitudes relacionadas", e);
        }
    }

    private Organization buscarOrganizacion(int idUsuario) {
        return organizations.buscarPorUsuario(idUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tu cuenta no tiene una organización registrada"));
    }

    private void validarColonia(Integer idColonia) {
        if (idColonia != null && !beneficiaries.existeColonia(idColonia)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La colonia indicada no existe");
        }
    }

    private void validarNombreParaRegistro(Beneficiary beneficiario, CreateBeneficiaryRequest datos) {
        if (beneficiario.idUsuario() == null && (datos.nombre() == null || datos.nombre().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El nombre del beneficiario es obligatorio");
        }
    }
}
