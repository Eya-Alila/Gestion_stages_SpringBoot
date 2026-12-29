package spring.stages.dto;

/** Affectation d'un enseignant encadrant ; {@code enseignantId == null} retire l'affectation. */
public record AffectationRequest(Long enseignantId) {
}
