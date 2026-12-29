package spring.stages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EtudiantRequest(
		@NotBlank(message = "Le nom est obligatoire") @Size(max = 50) String nom,
		@NotBlank(message = "Le prénom est obligatoire") @Size(max = 50) String prenom,
		@NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") @Size(max = 100) String email,
		@NotBlank(message = "Le mot de passe est obligatoire", groups = OnCreate.class)
		@Size(min = 6, max = 100, message = "Le mot de passe doit contenir au moins 6 caractères") String motDePasse,
		@NotBlank(message = "Le numéro étudiant est obligatoire") @Size(max = 20) String numeroEtudiant,
		@Size(max = 50) String filiere,
		@Size(max = 30) String niveau) {
}
