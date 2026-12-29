package spring.stages.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import spring.stages.model.StatutReunion;

public record ReunionRequest(
		@NotNull(message = "La date et l'heure sont obligatoires") LocalDateTime dateHeure,
		@Size(max = 150) String lieu,
		@Size(max = 1000) String ordreDuJour,
		@Size(max = 2000) String compteRendu,
		StatutReunion statut) {
}
