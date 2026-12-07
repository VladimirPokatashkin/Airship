package io.airship.airship.repositories;

import io.airship.airship.entities.Media;
import org.jspecify.annotations.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MediaRepository extends JpaRepository<Media, Long> {
    Optional<Media> findByName(String name);
	void deleteById(@NonNull Long id);
}