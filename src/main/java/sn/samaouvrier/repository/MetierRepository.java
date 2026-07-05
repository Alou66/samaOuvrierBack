package sn.samaouvrier.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.samaouvrier.entity.Metier;

import java.util.List;

public interface MetierRepository extends JpaRepository<Metier, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<Metier> findAllByOrderByNameAsc();
}
