package spring.stages.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import spring.stages.model.Enseignant;
import spring.stages.model.Entreprise;
import spring.stages.model.EtapeStage;
import spring.stages.model.Etudiant;
import spring.stages.model.Stage;
import spring.stages.model.StatutEtape;
import spring.stages.model.StatutStage;
import spring.stages.service.EnseignantService;
import spring.stages.service.EntrepriseService;
import spring.stages.service.EtapeService;
import spring.stages.service.EtudiantService;
import spring.stages.service.StageService;
import spring.stages.service.UtilisateurService;

/** Tests de l'interface SSR : connexion par formulaire, accès par rôle, pages Thymeleaf, validation, actions. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WebSsrTests {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private UtilisateurService utilisateurService;
	@Autowired
	private EnseignantService enseignantService;
	@Autowired
	private EtudiantService etudiantService;
	@Autowired
	private EntrepriseService entrepriseService;
	@Autowired
	private StageService stageService;
	@Autowired
	private EtapeService etapeService;

	private Stage stage;
	private EtapeStage etape;

	@BeforeEach
	void init() {
		utilisateurService.creerAdministrateur("Admin", "Root", "admin@iit.tn", "admin123");
		Enseignant sami = enseignantService.creer(new Enseignant("Ben Salah", "Sami", "sami@iit.tn", "Info", "GL"), "ens123");
		enseignantService.creer(new Enseignant("Trabelsi", "Leila", "leila@iit.tn", "Info", "Reseaux"), "ens123");
		Etudiant yassine = etudiantService.creer(new Etudiant("Gharbi", "Yassine", "yassine@iit.tn", "E001", "3GLID", "3"), "etu123");
		etudiantService.affecterEncadrant(yassine.getId(), sami.getId());
		Entreprise vermeg = entrepriseService.creer(new Entreprise("Vermeg", "Finance", "Lac", "Tunis", "v@v.tn", "71"));
		Stage s = new Stage("Plateforme de suivi", "desc", LocalDate.now(), LocalDate.now().plusMonths(3));
		s.setStatut(StatutStage.EN_COURS);
		stage = stageService.creer(yassine.getId(), vermeg.getId(), s);
		etape = etapeService.ajouter(stage.getId(), new EtapeStage("Conception UML", "diagrammes", LocalDate.now().plusDays(10)));
	}

	private UserRequestPostProcessor admin() {
		return user("admin@iit.tn").roles("ADMIN");
	}

	private UserRequestPostProcessor sami() {
		return user("sami@iit.tn").roles("ENSEIGNANT");
	}

	private UserRequestPostProcessor leila() {
		return user("leila@iit.tn").roles("ENSEIGNANT");
	}

	private UserRequestPostProcessor yassine() {
		return user("yassine@iit.tn").roles("ETUDIANT");
	}

	// ------------------------------------------------------------------ connexion / sécurité

	@Test
	void pageDeConnexionEstPubliqueEtLesAutresPagesRedirigentVersLogin() throws Exception {
		mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"))
				.andExpect(content().string(containsString("Se connecter")));
		mvc.perform(get("/admin")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
		mvc.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
	}

	@Test
	void connexionParFormulaire() throws Exception {
		mvc.perform(formLogin("/login").user("admin@iit.tn").password("admin123"))
				.andExpect(status().is3xxRedirection()).andExpect(authenticated().withRoles("ADMIN"));
		mvc.perform(formLogin("/login").user("admin@iit.tn").password("mauvais"))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
	}

	@Test
	void accueilRedirigeVersEspaceDuRole() throws Exception {
		mvc.perform(get("/").with(admin())).andExpect(redirectedUrl("/admin"));
		mvc.perform(get("/").with(sami())).andExpect(redirectedUrl("/enseignant"));
		mvc.perform(get("/").with(yassine())).andExpect(redirectedUrl("/etudiant"));
	}

	@Test
	void chaqueRoleNAccedeQuASonEspace() throws Exception {
		mvc.perform(get("/admin").with(yassine())).andExpect(status().isForbidden());
		mvc.perform(get("/admin/etudiants").with(sami())).andExpect(status().isForbidden());
		mvc.perform(get("/enseignant").with(admin())).andExpect(status().isForbidden());
		mvc.perform(get("/etudiant").with(sami())).andExpect(status().isForbidden());
	}

	@Test
	void formulaireSansJetonCsrfEstRefuse() throws Exception {
		mvc.perform(post("/admin/etudiants/1/supprimer").with(admin())).andExpect(status().isForbidden());
	}

	// ------------------------------------------------------------------ administrateur

	@Test
	void pagesAdministrateur() throws Exception {
		mvc.perform(get("/admin").with(admin())).andExpect(status().isOk()).andExpect(view().name("admin/dashboard"))
				.andExpect(content().string(containsString("Tableau de bord")));
		mvc.perform(get("/admin/etudiants").with(admin())).andExpect(status().isOk())
				.andExpect(content().string(containsString("Yassine Gharbi"))).andExpect(content().string(containsString("Sami Ben Salah")));
		mvc.perform(get("/admin/enseignants").with(admin())).andExpect(status().isOk()).andExpect(content().string(containsString("Leila Trabelsi")));
		mvc.perform(get("/admin/entreprises").with(admin())).andExpect(status().isOk()).andExpect(content().string(containsString("Vermeg")));
		mvc.perform(get("/admin/stages").with(admin())).andExpect(status().isOk()).andExpect(content().string(containsString("Plateforme de suivi")));
		mvc.perform(get("/admin/stages/" + stage.getId()).with(admin())).andExpect(status().isOk()).andExpect(view().name("suivi"))
				.andExpect(content().string(containsString("Conception UML")));
		mvc.perform(get("/admin/etudiants/nouveau").with(admin())).andExpect(status().isOk());
		mvc.perform(get("/admin/stages/nouveau").with(admin())).andExpect(status().isOk());
		mvc.perform(get("/admin/stages/" + stage.getId() + "/modifier").with(admin())).andExpect(status().isOk());
	}

	@Test
	void creationEtudiantValideEtInvalide() throws Exception {
		mvc.perform(post("/admin/etudiants").with(admin()).with(csrf())
				.param("nom", "Jlassi").param("prenom", "Karim").param("email", "karim@iit.tn")
				.param("motDePasse", "secret1").param("numeroEtudiant", "E777"))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/etudiants"));
		mvc.perform(get("/admin/etudiants").with(admin())).andExpect(content().string(containsString("Karim Jlassi")));

		// champs invalides : le formulaire est réaffiché avec les messages de validation
		mvc.perform(post("/admin/etudiants").with(admin()).with(csrf()).param("nom", "").param("prenom", "X")
				.param("email", "pas-un-email").param("numeroEtudiant", "E888"))
				.andExpect(status().isOk()).andExpect(view().name("admin/etudiant-form"))
				.andExpect(content().string(containsString("Le nom est obligatoire")))
				.andExpect(content().string(containsString("Email invalide")))
				.andExpect(content().string(containsString("Le mot de passe est obligatoire")));

		// doublon d'email : règle métier affichée dans le formulaire
		mvc.perform(post("/admin/etudiants").with(admin()).with(csrf()).param("nom", "Autre").param("prenom", "X")
				.param("email", "yassine@iit.tn").param("motDePasse", "secret1").param("numeroEtudiant", "E999"))
				.andExpect(status().isOk()).andExpect(content().string(containsString("déjà utilisée")));
	}

	@Test
	void affectationDUnEnseignant() throws Exception {
		Long leila = enseignantService.findByEmail("leila@iit.tn").getId();
		Long yassine = etudiantService.findByEmail("yassine@iit.tn").getId();
		mvc.perform(post("/admin/etudiants/" + yassine + "/encadrant").with(admin()).with(csrf()).param("enseignantId", leila.toString()))
				.andExpect(redirectedUrl("/admin/etudiants"));
		mvc.perform(get("/enseignant/stages/" + stage.getId()).with(leila())).andExpect(status().isOk());
	}

	@Test
	void ressourceInconnueAfficheLaPage404() throws Exception {
		mvc.perform(get("/admin/etudiants/99999/modifier").with(admin())).andExpect(status().isNotFound())
				.andExpect(view().name("error/404"));
	}

	// ------------------------------------------------------------------ enseignant et étudiant

	@Test
	void unEnseignantNeVoitQueLesStagesDeSesEtudiants() throws Exception {
		mvc.perform(get("/enseignant").with(sami())).andExpect(status().isOk());
		mvc.perform(get("/enseignant/stages").with(sami())).andExpect(content().string(containsString("Plateforme de suivi")));
		mvc.perform(get("/enseignant/stages").with(leila())).andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("Plateforme de suivi"))));
		mvc.perform(get("/enseignant/stages/" + stage.getId()).with(sami())).andExpect(status().isOk());
		mvc.perform(get("/enseignant/stages/" + stage.getId()).with(leila())).andExpect(status().isForbidden());
	}

	@Test
	void scenarioDeSuivi_declarationPuisValidation() throws Exception {
		// l'étudiant consulte son stage et déclare l'avancement puis soumet l'étape
		mvc.perform(get("/etudiant").with(yassine())).andExpect(status().isOk()).andExpect(content().string(containsString("Conception UML")));
		mvc.perform(post("/etudiant/etapes/" + etape.getId() + "/avancement").with(yassine()).with(csrf())
				.param("avancement", "100").param("commentaire", "terminé").param("soumettre", "on"))
				.andExpect(redirectedUrl("/etudiant/stages/" + stage.getId()));
		org.junit.jupiter.api.Assertions.assertEquals(StatutEtape.SOUMISE, etapeService.findById(etape.getId()).getStatut());

		// valeur hors bornes : refusée par la validation
		mvc.perform(post("/etudiant/etapes/" + etape.getId() + "/avancement").with(yassine()).with(csrf()).param("avancement", "150"))
				.andExpect(status().is3xxRedirection());

		// un autre enseignant ne peut pas valider ; l'encadrant, oui
		mvc.perform(post("/enseignant/etapes/" + etape.getId() + "/validation").with(leila()).with(csrf()).param("accepte", "true"))
				.andExpect(status().isForbidden());
		mvc.perform(post("/enseignant/etapes/" + etape.getId() + "/validation").with(sami()).with(csrf())
				.param("accepte", "true").param("commentaire", "Bravo"))
				.andExpect(redirectedUrl("/enseignant/stages/" + stage.getId()));
		org.junit.jupiter.api.Assertions.assertEquals(StatutEtape.VALIDEE, etapeService.findById(etape.getId()).getStatut());

		// observation, réunion et livrable
		mvc.perform(post("/enseignant/stages/" + stage.getId() + "/observations").with(sami()).with(csrf())
				.param("type", "RECOMMANDATION").param("contenu", "Ajouter des tests"))
				.andExpect(redirectedUrl("/enseignant/stages/" + stage.getId()));
		mvc.perform(post("/enseignant/stages/" + stage.getId() + "/reunions").with(sami()).with(csrf())
				.param("dateHeure", java.time.LocalDateTime.now().plusDays(2).withNano(0).toString()).param("lieu", "B12").param("ordreDuJour", "Point"))
				.andExpect(redirectedUrl("/enseignant/stages/" + stage.getId()));
		mvc.perform(post("/etudiant/stages/" + stage.getId() + "/livrables").with(yassine()).with(csrf())
				.param("titre", "Rapport").param("lien", "https://git.example/rapport"))
				.andExpect(redirectedUrl("/etudiant/stages/" + stage.getId()));

		mvc.perform(get("/etudiant/stages/" + stage.getId()).with(yassine())).andExpect(status().isOk())
				.andExpect(content().string(containsString("Ajouter des tests")))
				.andExpect(content().string(containsString("Rapport")))
				.andExpect(content().string(containsString("B12")));
	}

	@Test
	void regleMetierDansUneActionRedirigeAvecUnMessage() throws Exception {
		// déclarer l'avancement d'une étape déjà validée -> règle métier
		etapeService.declarerAvancement(etape.getId(), "yassine@iit.tn", 100, "ok", true);
		etapeService.valider(etape.getId(), "sami@iit.tn", true, "ok");
		mvc.perform(post("/etudiant/etapes/" + etape.getId() + "/avancement").with(yassine()).with(csrf())
				.header("Referer", "http://localhost/etudiant/stages/" + stage.getId()).param("avancement", "10"))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/etudiant/stages/" + stage.getId()))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash().attribute("erreur", containsString("déjà validée")));
	}

	/** Garantit qu'aucun gabarit Thymeleaf n'échoue au rendu (formulaires de création/modification inclus). */
	@Test
	void toutesLesPagesSeRendentSansErreur() throws Exception {
		Long idEns = enseignantService.findByEmail("sami@iit.tn").getId();
		Long idEtu = etudiantService.findByEmail("yassine@iit.tn").getId();
		Long idEntreprise = entrepriseService.findAll().get(0).getId();

		mvc.perform(post("/enseignant/stages/" + stage.getId() + "/reunions").with(sami()).with(csrf())
				.param("dateHeure", java.time.LocalDateTime.now().plusDays(2).withNano(0).toString()).param("lieu", "B12"));
		mvc.perform(post("/enseignant/stages/" + stage.getId() + "/observations").with(sami()).with(csrf())
				.param("type", "OBSERVATION").param("contenu", "RAS"));
		mvc.perform(post("/etudiant/stages/" + stage.getId() + "/livrables").with(yassine()).with(csrf())
				.param("titre", "Rapport").param("lien", "https://git.example/r"));

		String[] pagesAdmin = { "/admin", "/admin/etudiants", "/admin/etudiants/nouveau", "/admin/etudiants/" + idEtu + "/modifier",
				"/admin/enseignants", "/admin/enseignants/nouveau", "/admin/enseignants/" + idEns + "/modifier",
				"/admin/enseignants/" + idEns + "/etudiants",
				"/admin/entreprises", "/admin/entreprises/nouveau", "/admin/entreprises/" + idEntreprise + "/modifier",
				"/admin/stages", "/admin/stages/nouveau", "/admin/stages/" + stage.getId() + "/modifier", "/admin/stages/" + stage.getId() };
		for (String page : pagesAdmin) {
			mvc.perform(get(page).with(admin())).andExpect(status().isOk());
		}
		String[] pagesEnseignant = { "/enseignant", "/enseignant/etudiants", "/enseignant/stages", "/enseignant/stages/" + stage.getId() };
		for (String page : pagesEnseignant) {
			mvc.perform(get(page).with(sami())).andExpect(status().isOk());
		}
		String[] pagesEtudiant = { "/etudiant", "/etudiant/stages", "/etudiant/stages/" + stage.getId() };
		for (String page : pagesEtudiant) {
			mvc.perform(get(page).with(yassine())).andExpect(status().isOk());
		}
		mvc.perform(get("/admin/entreprises/nouveau").with(admin())).andExpect(content().string(containsString("Retour")))
				.andExpect(content().string(containsString("Secteur d’activité")));
	}
}
