package com.example.nutricom.services;

import com.example.nutricom.dto.BeneficiaryPreferenceRequest;
import com.example.nutricom.models.DietaryPreference;
import com.example.nutricom.models.PreferenceType;
import com.example.nutricom.repositories.DietaryPreferenceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DietaryPreferenceService {

    private final DietaryPreferenceRepository repository;

    public DietaryPreferenceService(DietaryPreferenceRepository repository) {
        this.repository = repository;
    }

    public List<PreferenceType> listarTipos() {
        return repository.listarCatalogo();
    }

    public List<DietaryPreference> listarPorBeneficiario(int idBeneficiario) {
        return repository.listarPorBeneficiario(idBeneficiario);
    }

    @Transactional
    public List<DietaryPreference> reemplazarDeBeneficiario(
            int idBeneficiario, List<BeneficiaryPreferenceRequest> preferencias) {
        if (preferencias == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La lista de preferencias es obligatoria");
        }
        List<Integer> idsTipo = preferencias.stream()
                .map(BeneficiaryPreferenceRequest::idTipoPreferencia)
                .toList();
        if (!repository.existenTodosLosTipos(idsTipo)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Uno o más tipos de preferencia no existen");
        }

        repository.eliminarRelaciones(idBeneficiario);
        for (BeneficiaryPreferenceRequest preferencia : preferencias) {
            String nombreTipo = repository.buscarNombreTipo(preferencia.idTipoPreferencia());
            repository.insertar(idBeneficiario, preferencia.idTipoPreferencia(), nombreTipo,
                    preferencia.descripcion(), preferencia.observaciones());
        }
        return repository.listarPorBeneficiario(idBeneficiario);
    }
}
