package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.samaouvrier.dto.request.MetierRequest;
import sn.samaouvrier.dto.response.MetierResponse;
import sn.samaouvrier.entity.Metier;
import sn.samaouvrier.exception.BusinessException;
import sn.samaouvrier.exception.ConflictException;
import sn.samaouvrier.exception.ResourceNotFoundException;
import sn.samaouvrier.mapper.MetierMapper;
import sn.samaouvrier.repository.MetierRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MetierService {

    private final MetierRepository metierRepository;
    private final MetierMapper     metierMapper;

    public List<MetierResponse> getAll() {
        return metierRepository.findAllByOrderByNameAsc()
                .stream().map(metierMapper::toResponse).toList();
    }

    @Transactional
    public MetierResponse create(MetierRequest req) {
        String name = req.getName().trim();
        if (metierRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Le métier \"" + name + "\" existe déjà.");
        }
        return metierMapper.toResponse(
                metierRepository.save(Metier.builder().name(name).build())
        );
    }

    @Transactional
    public MetierResponse update(Long id, MetierRequest req) {
        Metier metier = metierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Métier", id));
        String name = req.getName().trim();
        if (!metier.getName().equalsIgnoreCase(name) && metierRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Le métier \"" + name + "\" existe déjà.");
        }
        metier.setName(name);
        return metierMapper.toResponse(metierRepository.save(metier));
    }

    @Transactional
    public void delete(Long id) {
        Metier metier = metierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Métier", id));
        metierRepository.delete(metier);
    }

    // Appelé par AuthService, RequestService et AccountService pour valider
    // que le métier soumis fait partie de la liste gérée par l'admin.
    public void validateMetierExists(String name) {
        if (!metierRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessException(
                    "Le métier \"" + name + "\" n'est pas reconnu. Consultez GET /api/metiers pour la liste des métiers disponibles.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }
}
