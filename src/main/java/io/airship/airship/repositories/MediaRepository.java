package io.airship.airship.repositories;

import io.airship.airship.entities.Media;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MediaRepository extends JpaRepository<Media, Long> {
	String NAME_SEARCH_FILTER = """
			from media m
			where m.name = :name
			   or to_tsvector('russian', m.name) @@ plainto_tsquery('russian', :name)
			   or to_tsvector('russian', m.name) @@ to_tsquery('russian', nullif(:prefixQuery, ''))
			   or m.name ilike :pattern escape '!'
			""";

    Optional<Media> findByName(String name);

	@NativeQuery(
			value = "select m.* " + NAME_SEARCH_FILTER + """
					order by case
					    when m.name = :name then 0
					    when to_tsvector('russian', m.name) @@ plainto_tsquery('russian', :name) then 1
					    when to_tsvector('russian', m.name) @@ to_tsquery('russian', nullif(:prefixQuery, '')) then 2
					    else 3
					end, m.id desc
					""",
			countQuery = "select count(*) " + NAME_SEARCH_FILTER
	)
	Page<Media> searchByName(
			@Param("name") String name,
			@Param("pattern") String pattern,
			@Param("prefixQuery") String prefixQuery,
			Pageable pageable
	);

	void deleteById(@NonNull Long id);
}
