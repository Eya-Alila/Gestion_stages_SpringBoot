package spring.stages.dto;

import java.time.LocalDate;

import spring.stages.model.StatutStage;

public record StageResponse(Long id, String sujet, String description, LocalDate dateDebut, LocalDate dateFin,
		StatutStage statut, String statutLibelle, String tuteurNom, String tuteurEmail, Long etudiantId, String etudiantNom,
		Long entrepriseId, String entrepriseNom, Long encadrantId, String encadrantNom, int avancementGlobal) {
}
