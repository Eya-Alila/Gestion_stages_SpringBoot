package spring.stages.dto;

import java.time.Instant;

/** Réponse d'authentification : jeton JWT à envoyer dans l'en-tête {@code Authorization: Bearer <token>}. */
public record LoginResponse(String token, String type, Instant expireLe, String email, String nomComplet, String role) {
}
