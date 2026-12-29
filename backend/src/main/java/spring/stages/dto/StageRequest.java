package spring.stages.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import spring.stages.model.StatutStage;

/** {@code etudiantId} n'est exigé qu'à la création : le stagiaire d'un stage ne change pas. */
public record StageRequest(
		@NotBlank(message = "Le sujet est obligatoire") @Size(max = 150) String sujet,
		@Size(max = 2000) String description,
		@NotNull(message = "La date de début est obligatoire") LocalDate dateDebut,
		@NotNull(message = "La date de fin est obligatoire") LocalDate dateFin,
		@NotNull(message = "L'étudiant est obligatoire", groups = OnCreate.class) Long etudiantId,
		@NotNull(message = "L'entreprise est obligatoire") Long entrepriseId,
		@Size(max = 100) String tuteurNom,
		@Email(message = "Email du tuteur invalide") @Size(max = 100) String tuteurEmail,
		StatutStage statut) {
}
