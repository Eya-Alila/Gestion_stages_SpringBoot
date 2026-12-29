package spring.stages.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Déclaration d'avancement par l'étudiant ; {@code soumettre = true} soumet l'étape à validation. */
public record AvancementRequest(
		@Min(value = 0, message = "L'avancement minimum est 0 %") @Max(value = 100, message = "L'avancement maximum est 100 %") int avancement,
		@Size(max = 1000) String commentaire,
		boolean soumettre) {
}
