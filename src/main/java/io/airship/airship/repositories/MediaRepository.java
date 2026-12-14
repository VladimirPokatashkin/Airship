package io.airship.airship.repositories;

import io.airship.airship.entities.Media;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface MediaRepository extends JpaRepository<Media, Long> {
	String SEARCH_FILTER = """
			from media m
			where (cast(:collectionId as bigint) is null or exists (
			    select 1 from collection_to_media membership
			    where membership.collection_id = :collectionId and membership.media_id = m.id
			))
			and (m.name = :query
			   or to_tsvector('russian', m.name) @@ plainto_tsquery('russian', :query)
			   or to_tsvector('russian', m.name) @@ to_tsquery('russian', nullif(:prefixQuery, ''))
			   or m.name ilike :pattern escape '!'
			   or m.description = :query
			   or to_tsvector('russian', m.description) @@ plainto_tsquery('russian', :query)
			   or to_tsvector('russian', m.description) @@ to_tsquery('russian', nullif(:prefixQuery, ''))
			   or m.description ilike :pattern escape '!')
			""";

	@NativeQuery(
			value = "select m.* " + SEARCH_FILTER + """
					order by case
					    when m.name = :query then 0
					    when to_tsvector('russian', m.name) @@ plainto_tsquery('russian', :query) then 1
					    when to_tsvector('russian', m.name) @@ to_tsquery('russian', nullif(:prefixQuery, '')) then 2
					    when m.name ilike :pattern escape '!' then 3
					    when m.description = :query then 4
					    when to_tsvector('russian', m.description) @@ plainto_tsquery('russian', :query) then 5
					    when to_tsvector('russian', m.description) @@ to_tsquery('russian', nullif(:prefixQuery, '')) then 6
					    else 7
					end, m.id desc
					""",
			countQuery = "select count(*) " + SEARCH_FILTER
	)
	Page<Media> search(
			@Param("query") String query,
			@Param("pattern") String pattern,
			@Param("prefixQuery") String prefixQuery,
			@Param("collectionId") Long collectionId,
			Pageable pageable
	);

	void deleteById(@NonNull Long id);

	@Modifying
	@Query(value = "delete from collection_to_media where media_id = :mediaId", nativeQuery = true)
	void removeCollectionMemberships(@Param("mediaId") Long mediaId);

	@Query("""
			select m from media m
			where m.id in (
				select item.id from media_collections c join c.content item
				where c.id = :collectionId
			)
			""")
	Page<Media> findAllByCollectionId(@Param("collectionId") Long collectionId, Pageable pageable);
}
