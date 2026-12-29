package spring.stages.dto;

public record EnseignantResponse(Long id, String nom, String prenom, String email, String departement,
		String specialite, int nombreEtudiants) {
}
