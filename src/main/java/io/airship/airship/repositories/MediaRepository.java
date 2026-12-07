package io.airship.airship.repositories;

import io.airship.airship.entities.Media;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MediaRepository extends JpaRepository<Media, Long> {
    Optional<Media> findByName(String name);
	void deleteById(@NonNull Long id);

	@Query("""
			select m from media m
			where m.id in (
				select item.id from media_collections c join c.content item
				where c.id = :collectionId
			)
			""")
	Page<Media> findAllByCollectionId(@Param("collectionId") Long collectionId, Pageable pageable);
}
