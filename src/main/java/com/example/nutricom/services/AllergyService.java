package com.example.nutricom.services;

import com.example.nutricom.models.Allergy;
import com.example.nutricom.repositories.AllergyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AllergyService {

    private final AllergyRepository repository;

    public AllergyService(AllergyRepository repository) {
        this.repository = repository;
    }

    public List<Allergy> listarCatalogo() {
        return repository.listarCatalogo();
    }

    public List<Allergy> listarPorBeneficiario(int idBeneficiario) {
        return repository.listarPorBeneficiario(idBeneficiario);
    }

    @Transactional
    public List<Allergy> reemplazarDeBeneficiario(int idBeneficiario, List<Integer> idsAlergia) {
        if (idsAlergia == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La lista de alergias es obligatoria");
        }
        if (idsAlergia.stream().distinct().count() != idsAlergia.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No repitas alergias en la lista");
        }
        if (!repository.existenTodas(idsAlergia)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Una o más alergias no existen");
        }
        repository.eliminarRelaciones(idBeneficiario);
        repository.insertarRelaciones(idBeneficiario, idsAlergia);
        return repository.listarPorBeneficiario(idBeneficiario);
    }
}
