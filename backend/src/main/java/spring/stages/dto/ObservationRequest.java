package spring.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import spring.stages.model.TypeObservation;

public record ObservationRequest(
		@NotNull(message = "Le type est obligatoire") TypeObservation type,
		@NotBlank(message = "Le contenu est obligatoire") @Size(max = 2000) String contenu) {
}
