package spring.stages.controller.rest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import spring.stages.dto.LoginRequest;
import spring.stages.dto.LoginResponse;
import spring.stages.model.Utilisateur;
import spring.stages.security.JwtService;
import spring.stages.service.UtilisateurService;

/** Authentification de l'API : échange email / mot de passe contre un jeton JWT. */
@RestController
@RequestMapping("/api/auth")
public class AuthRestController {

	@Autowired
	private AuthenticationConfiguration authenticationConfiguration;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private UtilisateurService utilisateurService;

	// http://localhost:8080/api/auth/login (POST)
	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) throws Exception {
		Authentication auth = authenticationConfiguration.getAuthenticationManager()
				.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(request.email().trim().toLowerCase(),
						request.motDePasse()));
		Jwt jwt = jwtService.genererToken(auth);
		Utilisateur u = utilisateurService.findByEmail(auth.getName());
		return new LoginResponse(jwt.getTokenValue(), "Bearer", jwt.getExpiresAt(), u.getEmail(), u.getNomComplet(),
				u.getRole().name());
	}

	// http://localhost:8080/api/auth/me (GET) : utilisateur courant d'après le jeton
	@GetMapping("/me")
	public LoginResponse me(Authentication auth) {
		Utilisateur u = utilisateurService.findByEmail(auth.getName());
		return new LoginResponse(null, null, null, u.getEmail(), u.getNomComplet(), u.getRole().name());
	}
}
