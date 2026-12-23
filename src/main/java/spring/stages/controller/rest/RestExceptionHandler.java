package spring.stages.controller.rest;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponse;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import spring.stages.exception.BusinessException;
import spring.stages.exception.ResourceNotFoundException;

/**
 * Gestion centralisée des erreurs de l'API : toutes les erreurs sont renvoyées au format
 * {@code application/problem+json} (RFC 9457, classe {@link ProblemDetail}).
 */
@RestControllerAdvice(basePackages = "spring.stages.controller.rest")
public class RestExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

	@ExceptionHandler(ResourceNotFoundException.class)
	public ProblemDetail ressourceIntrouvable(ResourceNotFoundException ex) {
		return probleme(HttpStatus.NOT_FOUND, "Ressource introuvable", ex.getMessage());
	}

	@ExceptionHandler(BusinessException.class)
	public ProblemDetail regleMetier(BusinessException ex) {
		return probleme(HttpStatus.CONFLICT, "Règle métier non respectée", ex.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail validation(MethodArgumentNotValidException ex) {
		Map<String, String> erreurs = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors().forEach(e -> erreurs.putIfAbsent(e.getField(), e.getDefaultMessage()));
		ProblemDetail pd = probleme(HttpStatus.BAD_REQUEST, "Données invalides", "Certains champs sont invalides.");
		pd.setProperty("erreurs", erreurs);
		return pd;
	}

	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
	public ProblemDetail requeteIllisible(Exception ex) {
		return probleme(HttpStatus.BAD_REQUEST, "Requête illisible",
				"Le corps ou un paramètre de la requête est mal formé (format de date, valeur d'énumération...).");
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ProblemDetail accesRefuse(AccessDeniedException ex) {
		return probleme(HttpStatus.FORBIDDEN, "Accès refusé", "Vous n'avez pas le droit d'accéder à cette ressource.");
	}

	@ExceptionHandler(AuthenticationException.class)
	public ProblemDetail authentification(AuthenticationException ex) {
		return probleme(HttpStatus.UNAUTHORIZED, "Authentification échouée", "Email ou mot de passe incorrect.");
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail erreurInterne(Exception ex) {
		// Erreurs « HTTP » déjà décrites par Spring MVC (404 route inconnue, 405 méthode...) : on garde leur statut
		if (ex instanceof ErrorResponse erreur) {
			return erreur.getBody();
		}
		log.error("Erreur interne de l'API", ex);
		return probleme(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne", "Une erreur inattendue est survenue.");
	}

	private ProblemDetail probleme(HttpStatus statut, String titre, String detail) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(statut, detail);
		pd.setTitle(titre);
		return pd;
	}
}
