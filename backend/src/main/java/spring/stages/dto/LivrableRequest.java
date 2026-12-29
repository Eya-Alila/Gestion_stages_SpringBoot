package spring.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LivrableRequest(
		@NotBlank(message = "Le titre est obligatoire") @Size(max = 120) String titre,
		@Size(max = 1000) String description,
		@Size(max = 500) String lien,
		Long etapeId) {
}
