package spring.stages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EntrepriseRequest(
		@NotBlank(message = "Le nom de l'entreprise est obligatoire") @Size(max = 100) String nom,
		@Size(max = 80) String secteur,
		@Size(max = 150) String adresse,
		@Size(max = 60) String ville,
		@Email(message = "Email invalide") @Size(max = 100) String email,
		@Size(max = 30) String telephone,
		@Size(max = 150) String siteWeb) {
}
