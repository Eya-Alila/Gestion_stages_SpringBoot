package spring.stages.dto;

import java.time.LocalDateTime;

import spring.stages.model.StatutReunion;

public record ReunionResponse(Long id, Long stageId, LocalDateTime dateHeure, String lieu, String ordreDuJour,
		String compteRendu, StatutReunion statut, String statutLibelle) {
}
