package spring.stages.dto;

import java.time.LocalDateTime;

public record LivrableResponse(Long id, Long stageId, String titre, String description, String lien,
		LocalDateTime dateDepot, Long etapeId, String etapeTitre) {
}
