package spring.stages.dto;

import java.util.List;

/** Vue complète du suivi d'un stage : informations, étapes, livrables, réunions et observations. */
public record SuiviStageResponse(StageResponse stage, List<EtapeResponse> etapes, List<LivrableResponse> livrables,
		List<ReunionResponse> reunions, List<ObservationResponse> observations) {
}
