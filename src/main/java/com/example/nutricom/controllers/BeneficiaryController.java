package com.example.nutricom.controllers;

import com.example.nutricom.dto.CreateBeneficiaryRequest;
import com.example.nutricom.dto.BeneficiaryCatalogsResponse;
import com.example.nutricom.dto.ReplaceBeneficiaryAllergiesRequest;
import com.example.nutricom.dto.ReplaceBeneficiaryPreferencesRequest;
import com.example.nutricom.models.Allergy;
import com.example.nutricom.dto.Mensaje;
import com.example.nutricom.dto.UsuarioToken;
import com.example.nutricom.models.Beneficiary;
import com.example.nutricom.models.DietaryPreference;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
import com.example.nutricom.services.AllergyService;
import com.example.nutricom.services.BeneficiaryService;
import com.example.nutricom.services.DietaryPreferenceService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/beneficiarios")
public class BeneficiaryController {

    private final BeneficiaryService service;
    private final AllergyService allergyService;
    private final DietaryPreferenceService dietaryPreferenceService;

    public BeneficiaryController(BeneficiaryService service, AllergyService allergyService,
                                 DietaryPreferenceService dietaryPreferenceService) {
        this.service = service;
        this.allergyService = allergyService;
        this.dietaryPreferenceService = dietaryPreferenceService;
    }

    @GetMapping
    @RequiereRol(Roles.ADMIN)
    public List<Beneficiary> listarTodos() {
        return service.listarTodos();
    }

    @GetMapping("/mia")
    @RequiereRol(Roles.BENEFICIARIO)
    public Beneficiary buscarMio(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.buscarMio(usuario.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol({Roles.BENEFICIARIO, Roles.ORGANIZACION})
    public Beneficiary crear(@RequestAttribute("usuario") UsuarioToken usuario,
                             @Valid @RequestBody CreateBeneficiaryRequest datos) {
        if (Roles.BENEFICIARIO.equals(usuario.role())) {
            return service.crearParaMiCuenta(usuario.id(), datos);
        }
        return service.registrarPorMiOrganizacion(usuario.id(), datos);
    }

    @PutMapping("/mia")
    @RequiereRol(Roles.BENEFICIARIO)
    public Beneficiary actualizarMio(@RequestAttribute("usuario") UsuarioToken usuario,
                                     @Valid @RequestBody CreateBeneficiaryRequest datos) {
        return service.actualizarMio(usuario.id(), datos);
    }

    @GetMapping("/catalogos")
    public BeneficiaryCatalogsResponse obtenerCatalogos() {
        return new BeneficiaryCatalogsResponse(
                dietaryPreferenceService.listarTipos(), allergyService.listarCatalogo());
    }

    @GetMapping("/mia/preferencias")
    @RequiereRol(Roles.BENEFICIARIO)
    public List<DietaryPreference> listarMisPreferencias(@RequestAttribute("usuario") UsuarioToken usuario) {
        return dietaryPreferenceService.listarPorBeneficiario(service.buscarIdMio(usuario.id()));
    }

    @PutMapping("/mia/preferencias")
    @RequiereRol(Roles.BENEFICIARIO)
    public List<DietaryPreference> actualizarMisPreferencias(
            @RequestAttribute("usuario") UsuarioToken usuario,
            @Valid @RequestBody ReplaceBeneficiaryPreferencesRequest datos) {
        return dietaryPreferenceService.reemplazarDeBeneficiario(
                service.buscarIdMio(usuario.id()), datos.preferencias());
    }

    @GetMapping("/mia/alergias")
    @RequiereRol(Roles.BENEFICIARIO)
    public List<Allergy> listarMisAlergias(@RequestAttribute("usuario") UsuarioToken usuario) {
        return allergyService.listarPorBeneficiario(service.buscarIdMio(usuario.id()));
    }

    @PutMapping("/mia/alergias")
    @RequiereRol(Roles.BENEFICIARIO)
    public List<Allergy> actualizarMisAlergias(
            @RequestAttribute("usuario") UsuarioToken usuario,
            @Valid @RequestBody ReplaceBeneficiaryAllergiesRequest datos) {
        return allergyService.reemplazarDeBeneficiario(
                service.buscarIdMio(usuario.id()), datos.alergias());
    }

    @GetMapping("/registrados")
    @RequiereRol(Roles.ORGANIZACION)
    public List<Beneficiary> listarDeMiOrganizacion(@RequestAttribute("usuario") UsuarioToken usuario) {
        return service.listarDeMiOrganizacion(usuario.id());
    }

    @GetMapping("/registrados/{id}/preferencias")
    @RequiereRol(Roles.ORGANIZACION)
    public List<DietaryPreference> listarPreferenciasDeRegistrado(
            @RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        return dietaryPreferenceService.listarPorBeneficiario(
                service.buscarIdDeMiOrganizacion(usuario.id(), id));
    }

    @PutMapping("/registrados/{id}/preferencias")
    @RequiereRol(Roles.ORGANIZACION)
    public List<DietaryPreference> actualizarPreferenciasDeRegistrado(
            @RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id,
            @Valid @RequestBody ReplaceBeneficiaryPreferencesRequest datos) {
        return dietaryPreferenceService.reemplazarDeBeneficiario(
                service.buscarIdDeMiOrganizacion(usuario.id(), id), datos.preferencias());
    }

    @GetMapping("/registrados/{id}/alergias")
    @RequiereRol(Roles.ORGANIZACION)
    public List<Allergy> listarAlergiasDeRegistrado(
            @RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id) {
        return allergyService.listarPorBeneficiario(service.buscarIdDeMiOrganizacion(usuario.id(), id));
    }

    @PutMapping("/registrados/{id}/alergias")
    @RequiereRol(Roles.ORGANIZACION)
    public List<Allergy> actualizarAlergiasDeRegistrado(
            @RequestAttribute("usuario") UsuarioToken usuario, @PathVariable int id,
            @Valid @RequestBody ReplaceBeneficiaryAllergiesRequest datos) {
        return allergyService.reemplazarDeBeneficiario(
                service.buscarIdDeMiOrganizacion(usuario.id(), id), datos.alergias());
    }

    @PutMapping("/registrados/{id}")
    @RequiereRol(Roles.ORGANIZACION)
    public Beneficiary actualizarDeMiOrganizacion(@RequestAttribute("usuario") UsuarioToken usuario,
                                                  @PathVariable int id,
                                                  @Valid @RequestBody CreateBeneficiaryRequest datos) {
        return service.actualizarDeMiOrganizacion(usuario.id(), id, datos);
    }

    @GetMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public Beneficiary buscarPorId(@PathVariable int id) {
        return service.buscarPorId(id);
    }

    @GetMapping("/{id}/preferencias")
    @RequiereRol(Roles.ADMIN)
    public List<DietaryPreference> listarPreferencias(@PathVariable int id) {
        service.buscarPorId(id);
        return dietaryPreferenceService.listarPorBeneficiario(id);
    }

    @PutMapping("/{id}/preferencias")
    @RequiereRol(Roles.ADMIN)
    public List<DietaryPreference> actualizarPreferencias(
            @PathVariable int id, @Valid @RequestBody ReplaceBeneficiaryPreferencesRequest datos) {
        service.buscarPorId(id);
        return dietaryPreferenceService.reemplazarDeBeneficiario(id, datos.preferencias());
    }

    @GetMapping("/{id}/alergias")
    @RequiereRol(Roles.ADMIN)
    public List<Allergy> listarAlergias(@PathVariable int id) {
        service.buscarPorId(id);
        return allergyService.listarPorBeneficiario(id);
    }

    @PutMapping("/{id}/alergias")
    @RequiereRol(Roles.ADMIN)
    public List<Allergy> actualizarAlergias(
            @PathVariable int id, @Valid @RequestBody ReplaceBeneficiaryAllergiesRequest datos) {
        service.buscarPorId(id);
        return allergyService.reemplazarDeBeneficiario(id, datos.alergias());
    }

    @PutMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public Beneficiary actualizar(@PathVariable int id,
                                  @Valid @RequestBody CreateBeneficiaryRequest datos) {
        return service.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public Mensaje eliminar(@PathVariable int id) {
        service.eliminar(id);
        return new Mensaje("El beneficiario " + id + " fue eliminado");
    }
}
