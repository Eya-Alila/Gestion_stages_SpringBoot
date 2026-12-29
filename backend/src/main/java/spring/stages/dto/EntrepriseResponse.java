package spring.stages.dto;

public record EntrepriseResponse(Long id, String nom, String secteur, String adresse, String ville, String email,
		String telephone, String siteWeb) {
}
