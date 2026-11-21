package kz.kyzuzatu.repo;

import kz.kyzuzatu.domain.Photo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhotoRepository extends JpaRepository<Photo, Long> {
}
