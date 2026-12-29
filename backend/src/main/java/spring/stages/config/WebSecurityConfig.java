package spring.stages.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sécurité de l'interface web (SSR) : approche « stateful ».
 * Connexion par formulaire (/login), session HTTP, protection CSRF active (Thymeleaf ajoute
 * automatiquement le jeton aux formulaires {@code th:action}) et accès par préfixe d'URL selon le rôle.
 * Cette chaîne s'applique à tout ce que la chaîne JWT de l'API ({@code /api/**}, @Order(1)) ne traite pas.
 * {@code /csr/**} ne sert que hors Docker (profils h2 et dev) : dans Docker, le conteneur front livre ces fichiers.
 */
@Configuration
public class WebSecurityConfig {

	@Bean
	@Order(2)
	public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
		http.authorizeHttpRequests(auth -> auth
				.requestMatchers("/login", "/css/**", "/js/**", "/csr/**", "/error", "/favicon.ico", "/actuator/health/**").permitAll()
				.requestMatchers("/admin/**").hasRole("ADMIN")
				.requestMatchers("/enseignant/**").hasRole("ENSEIGNANT")
				.requestMatchers("/etudiant/**").hasRole("ETUDIANT")
				.anyRequest().authenticated())
				.formLogin(form -> form
						.loginPage("/login")
						.defaultSuccessUrl("/", false)
						.failureUrl("/login?error")
						.permitAll())
				.logout(logout -> logout
						.logoutUrl("/logout")
						.logoutSuccessUrl("/login?logout")
						.permitAll());
		return http.build();
	}
}
