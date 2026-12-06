package io.airship.airship.entities;

import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity(name = "media_collections")
@NoArgsConstructor
@Getter
@Setter
public class MediaCollection {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	@Column()
	private String description;

	@ManyToMany
	@JoinTable(
			name = "collection_to_media",
			joinColumns = @JoinColumn(name = "collection_id"),
			inverseJoinColumns = @JoinColumn(name = "media_id")
	)
	private Set<Media> media = new HashSet<>();
}