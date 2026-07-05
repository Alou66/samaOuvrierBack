package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.samaouvrier.dto.response.CityResponse;
import sn.samaouvrier.entity.City;
import sn.samaouvrier.exception.BusinessException;
import sn.samaouvrier.exception.ConflictException;
import sn.samaouvrier.exception.ResourceNotFoundException;
import sn.samaouvrier.mapper.CityMapper;
import sn.samaouvrier.repository.CityRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CityService {

    private final CityRepository cityRepository;
    private final CityMapper     cityMapper;

    public List<CityResponse> getAllCities() {
        return cityRepository.findAllByOrderByNameAsc()
                .stream().map(cityMapper::toResponse).toList();
    }

    @Transactional
    public CityResponse addCity(String name) {
        String normalized = name.trim();
        if (cityRepository.existsByNameIgnoreCase(normalized)) {
            throw new ConflictException("La ville \"" + normalized + "\" existe déjà.");
        }
        City city = cityRepository.save(City.builder().name(normalized).build());
        return cityMapper.toResponse(city);
    }

    // Appelé par AuthService lors de l'inscription pour vérifier que la ville
    // soumise fait partie de la liste gérée par l'admin.
    public void validateCityExists(String name) {
        if (!cityRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessException(
                    "La ville \"" + name + "\" n'est pas reconnue. Consultez GET /api/cities pour la liste des villes disponibles.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    @Transactional
    public void deleteCity(Long cityId) {
        City city = cityRepository.findById(cityId)
                .orElseThrow(() -> new ResourceNotFoundException("Ville", cityId));
        cityRepository.delete(city);
    }
}
