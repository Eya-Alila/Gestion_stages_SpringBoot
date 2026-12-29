package spring.stages.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import spring.stages.model.StatutEtape;

public record EtapeResponse(Long id, Long stageId, String titre, String description, LocalDate dateEcheance,
		StatutEtape statut, String statutLibelle, int avancement, String commentaireEtudiant, String commentaireEnseignant,
		LocalDateTime dateDeclaration, LocalDateTime dateValidation) {
}
