package io.airship.airship.repositories;

import io.airship.airship.entities.MediaCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MediaCollectionRepository extends JpaRepository<MediaCollection, Long> {
	@Query("""
			select c.id from media_collections c join c.content item
			where item.id = :mediaId
			""")
	List<Long> findIdsContainingMedia(@Param("mediaId") Long mediaId);
}