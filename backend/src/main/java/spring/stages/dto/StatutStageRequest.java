package spring.stages.dto;

import jakarta.validation.constraints.NotNull;
import spring.stages.model.StatutStage;

public record StatutStageRequest(@NotNull(message = "Le statut est obligatoire") StatutStage statut) {
}
