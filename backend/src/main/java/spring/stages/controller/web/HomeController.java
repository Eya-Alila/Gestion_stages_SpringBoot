package spring.stages.controller.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Page d'accueil : redirige l'utilisateur connecté vers l'espace de son rôle. */
@Controller
public class HomeController {

	@GetMapping("/")
	public String accueil(Authentication auth) {
		boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
		boolean enseignant = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ENSEIGNANT"));
		if (admin) {
			return "redirect:/admin";
		}
		return enseignant ? "redirect:/enseignant" : "redirect:/etudiant";
	}
}
