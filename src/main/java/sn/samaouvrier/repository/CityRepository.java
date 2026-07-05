package sn.samaouvrier.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.samaouvrier.entity.City;

import java.util.List;
import java.util.Optional;

public interface CityRepository extends JpaRepository<City, Long> {

    List<City> findAllByOrderByNameAsc();

    Optional<City> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
