package spring.stages.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EtapeRequest(
		@NotBlank(message = "Le titre est obligatoire") @Size(max = 120) String titre,
		@Size(max = 1000) String description,
		LocalDate dateEcheance) {
}
