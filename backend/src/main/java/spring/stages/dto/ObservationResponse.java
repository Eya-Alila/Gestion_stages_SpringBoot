package spring.stages.dto;

import java.time.LocalDateTime;

import spring.stages.model.TypeObservation;

public record ObservationResponse(Long id, Long stageId, TypeObservation type, String typeLibelle, String contenu,
		LocalDateTime dateCreation, String auteurNom) {
}
