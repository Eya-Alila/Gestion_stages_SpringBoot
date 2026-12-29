package spring.stages.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Décision de l'encadrant : {@code accepte = true} valide l'étape, {@code false} la refuse. */
public record ValidationEtapeRequest(
		@NotNull(message = "La décision (accepte) est obligatoire") Boolean accepte,
		@Size(max = 1000) String commentaire) {
}
