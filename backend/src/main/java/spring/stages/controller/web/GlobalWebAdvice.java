package spring.stages.controller.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import spring.stages.exception.BusinessException;
import spring.stages.exception.ResourceNotFoundException;
import spring.stages.model.Utilisateur;
import spring.stages.service.UtilisateurService;

/**
 * Elements communs à toutes les pages SSR : utilisateur connecté (barre de navigation) et
 * traduction des exceptions métier en messages ou en pages d'erreur.
 */
@ControllerAdvice(basePackages = "spring.stages.controller.web")
public class GlobalWebAdvice {

	@Autowired
	private UtilisateurService utilisateurService;

	/** Utilisateur connecté, disponible dans toutes les vues sous le nom {@code utilisateur}. */
	@ModelAttribute("utilisateur")
	public Utilisateur utilisateurConnecte() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || auth instanceof AnonymousAuthenticationToken || !auth.isAuthenticated()) {
			return null;
		}
		return utilisateurService.findByEmail(auth.getName());
	}

	/** Chemin de la requête courante (pour surligner le lien actif du menu). */
	@ModelAttribute("chemin")
	public String cheminCourant(HttpServletRequest request) {
		return request.getRequestURI();
	}

	/** Règle métier violée pendant une action : retour à la page précédente avec un message d'erreur. */
	@ExceptionHandler(BusinessException.class)
	public String regleMetier(BusinessException ex, HttpServletRequest request, RedirectAttributes ra) {
		ra.addFlashAttribute("erreur", ex.getMessage());
		return "redirect:" + pagePrecedente(request);
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public String introuvable(ResourceNotFoundException ex, Model model) {
		model.addAttribute("message", ex.getMessage());
		return "error/404";
	}

	private String pagePrecedente(HttpServletRequest request) {
		String referer = request.getHeader("Referer");
		if (referer == null) {
			return "/";
		}
		// uniquement le chemin local, pour éviter toute redirection ouverte
		int debutChemin = referer.indexOf('/', referer.indexOf("//") + 2);
		return debutChemin < 0 ? "/" : referer.substring(debutChemin);
	}
}
