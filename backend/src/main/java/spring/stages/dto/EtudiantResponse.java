package spring.stages.dto;

public record EtudiantResponse(Long id, String nom, String prenom, String email, String numeroEtudiant,
		String filiere, String niveau, Long encadrantId, String encadrantNom) {
}
