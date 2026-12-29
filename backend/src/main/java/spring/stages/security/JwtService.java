package spring.stages.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Génération des jetons JWT (HS256) de l'API stateless. */
@Service
public class JwtService {

	public static final String CLAIM_ROLES = "roles";

	@Autowired
	private JwtEncoder jwtEncoder;

	@Value("${app.jwt.expiration-minutes:120}")
	private long expirationMinutes;

	/** Crée un jeton pour l'utilisateur authentifié : sujet = email, claim {@code roles} = ["ADMIN"|"ENSEIGNANT"|"ETUDIANT"]. */
	public Jwt genererToken(Authentication authentication) {
		Instant maintenant = Instant.now();
		List<String> roles = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
				.map(a -> a.startsWith("ROLE_") ? a.substring(5) : a).toList();
		JwtClaimsSet claims = JwtClaimsSet.builder().issuer("gestion-stages").subject(authentication.getName())
				.issuedAt(maintenant).expiresAt(maintenant.plus(expirationMinutes, ChronoUnit.MINUTES))
				.claim(CLAIM_ROLES, roles).build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims));
	}
}
