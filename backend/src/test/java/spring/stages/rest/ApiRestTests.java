package spring.stages.rest;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import spring.stages.model.Enseignant;
import spring.stages.model.Entreprise;
import spring.stages.model.EtapeStage;
import spring.stages.model.Etudiant;
import spring.stages.model.Stage;
import spring.stages.model.StatutStage;
import spring.stages.service.EnseignantService;
import spring.stages.service.EntrepriseService;
import spring.stages.service.EtapeService;
import spring.stages.service.EtudiantService;
import spring.stages.service.StageService;
import spring.stages.service.UtilisateurService;

/** Tests d'intégration de l'API REST sécurisée par JWT (MockMvc + base H2). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiRestTests {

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
		Stage s = new Stage("Plateforme", "desc", LocalDate.now(), LocalDate.now().plusMonths(3));
		s.setStatut(StatutStage.EN_COURS);
		stage = stageService.creer(yassine.getId(), vermeg.getId(), s);
		etape = etapeService.ajouter(stage.getId(), new EtapeStage("Conception", "UML", LocalDate.now().plusDays(10)));
	}

	/** Se connecte via l'API et retourne l'en-tête Authorization. */
	private String bearer(String email, String motDePasse) throws Exception {
		MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"motDePasse\":\"" + motDePasse + "\"}"))
				.andExpect(status().isOk()).andReturn();
		String body = r.getResponse().getContentAsString();
		int debut = body.indexOf("\"token\":\"") + 9;
		return "Bearer " + body.substring(debut, body.indexOf('"', debut));
	}

	// ------------------------------------------------------------------ authentification

	@Test
	void corsAutoriseSeulementLeFront() throws Exception {
		mvc.perform(options("/api/etudiant/stage").header("Origin", "http://localhost:3000")
				.header("Access-Control-Request-Method", "GET")
				.header("Access-Control-Request-Headers", "authorization"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
		mvc.perform(options("/api/etudiant/stage").header("Origin", "http://autre-site.tn")
				.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
	}

	@Test
	void loginRetourneUnJwtEtLeRole() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"admin@iit.tn\",\"motDePasse\":\"admin123\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.type", is("Bearer")))
				.andExpect(jsonPath("$.role", is("ADMIN")))
				.andExpect(jsonPath("$.token").isNotEmpty());
	}

	@Test
	void loginAvecMauvaisMotDePasseRetourne401() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"admin@iit.tn\",\"motDePasse\":\"faux\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title", is("Authentification échouée")));
	}

	@Test
	void loginAvecDonneesInvalidesRetourne400() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erreurs.email").exists());
	}

	// ------------------------------------------------------------------ contrôle d'accès par rôle

	@Test
	void sansJetonLAccesEstRefuse() throws Exception {
		mvc.perform(get("/api/admin/etudiants")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/etudiant/stage")).andExpect(status().isUnauthorized());
	}

	@Test
	void unRoleNePeutPasAccederAuxRessourcesDesAutres() throws Exception {
		String etudiant = bearer("yassine@iit.tn", "etu123");
		String enseignant = bearer("sami@iit.tn", "ens123");
		mvc.perform(get("/api/admin/etudiants").header("Authorization", etudiant)).andExpect(status().isForbidden());
		mvc.perform(get("/api/enseignant/etudiants").header("Authorization", etudiant)).andExpect(status().isForbidden());
		mvc.perform(get("/api/etudiant/stage").header("Authorization", enseignant)).andExpect(status().isForbidden());
		mvc.perform(get("/api/admin/statistiques").header("Authorization", enseignant)).andExpect(status().isForbidden());
	}

	// ------------------------------------------------------------------ administrateur

	@Test
	void adminCreeUnEtudiantPuisRefuseLesDoublonsEtLesDonneesInvalides() throws Exception {
		String admin = bearer("admin@iit.tn", "admin123");
		String json = "{\"nom\":\"Jlassi\",\"prenom\":\"Karim\",\"email\":\"karim@iit.tn\",\"motDePasse\":\"secret1\","
				+ "\"numeroEtudiant\":\"E777\",\"filiere\":\"3GLID\",\"niveau\":\"3\"}";

		mvc.perform(post("/api/admin/etudiants").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.email", is("karim@iit.tn")))
				.andExpect(jsonPath("$.motDePasse").doesNotExist());

		// email déjà utilisé -> 409
		mvc.perform(post("/api/admin/etudiants").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail", containsString("déjà utilisée")));

		// données invalides -> 400 avec le détail par champ
		mvc.perform(post("/api/admin/etudiants").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
				.content("{\"nom\":\"\",\"prenom\":\"X\",\"email\":\"pas-un-email\",\"numeroEtudiant\":\"E1\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erreurs.nom").exists())
				.andExpect(jsonPath("$.erreurs.email").exists())
				.andExpect(jsonPath("$.erreurs.motDePasse").exists());

		// ressource inconnue -> 404 ; route inconnue -> 404
		mvc.perform(get("/api/admin/etudiants/99999").header("Authorization", admin)).andExpect(status().isNotFound());
		mvc.perform(get("/api/admin/inconnu").header("Authorization", admin)).andExpect(status().isNotFound());
	}

	@Test
	void adminAffecteUnEnseignantEtConsulteStagesEtStatistiques() throws Exception {
		String admin = bearer("admin@iit.tn", "admin123");
		Long leila = enseignantService.findByEmail("leila@iit.tn").getId();
		Long yassine = etudiantService.findByEmail("yassine@iit.tn").getId();

		mvc.perform(put("/api/admin/etudiants/" + yassine + "/encadrant").header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"enseignantId\":" + leila + "}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.encadrantNom", is("Leila Trabelsi")));

		mvc.perform(get("/api/admin/stages").header("Authorization", admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].encadrantNom", is("Leila Trabelsi")))
				.andExpect(jsonPath("$[0].entrepriseNom", is("Vermeg")));

		mvc.perform(get("/api/admin/statistiques").header("Authorization", admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalStages", is(1)))
				.andExpect(jsonPath("$.stagesParStatut.EN_COURS", is(1)));
	}

	@Test
	void adminNePeutPasSupprimerUneEntrepriseAvecDesStages() throws Exception {
		String admin = bearer("admin@iit.tn", "admin123");
		Long id = entrepriseService.findAll().get(0).getId();
		mvc.perform(delete("/api/admin/entreprises/" + id).header("Authorization", admin)).andExpect(status().isConflict());
	}

	// ------------------------------------------------------------------ enseignant et étudiant : scénario de suivi

	@Test
	void scenarioDeSuivi_declarationEtudiantPuisValidationEncadrant() throws Exception {
		String etudiant = bearer("yassine@iit.tn", "etu123");
		String sami = bearer("sami@iit.tn", "ens123");
		String leila = bearer("leila@iit.tn", "ens123");

		mvc.perform(get("/api/enseignant/etudiants").header("Authorization", sami))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(get("/api/enseignant/etudiants").header("Authorization", leila))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));

		// un autre enseignant ne voit pas le stage
		mvc.perform(get("/api/enseignant/stages/" + stage.getId() + "/suivi").header("Authorization", leila))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/enseignant/stages/" + stage.getId() + "/suivi").header("Authorization", sami))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.etapes", hasSize(1)));

		// l'étudiant déclare puis soumet l'étape
		mvc.perform(put("/api/etudiant/etapes/" + etape.getId() + "/avancement").header("Authorization", etudiant)
				.contentType(MediaType.APPLICATION_JSON).content("{\"avancement\":60,\"commentaire\":\"en cours\",\"soumettre\":false}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.statut", is("EN_COURS"))).andExpect(jsonPath("$.avancement", is(60)));
		mvc.perform(put("/api/etudiant/etapes/" + etape.getId() + "/avancement").header("Authorization", etudiant)
				.contentType(MediaType.APPLICATION_JSON).content("{\"avancement\":120}"))
				.andExpect(status().isBadRequest());
		mvc.perform(put("/api/etudiant/etapes/" + etape.getId() + "/avancement").header("Authorization", etudiant)
				.contentType(MediaType.APPLICATION_JSON).content("{\"avancement\":100,\"commentaire\":\"fini\",\"soumettre\":true}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.statut", is("SOUMISE")));

		// l'encadrant voit l'étape à valider, mais pas l'autre enseignant
		mvc.perform(get("/api/enseignant/etapes/a-valider").header("Authorization", sami)).andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(put("/api/enseignant/etapes/" + etape.getId() + "/validation").header("Authorization", leila)
				.contentType(MediaType.APPLICATION_JSON).content("{\"accepte\":true}")).andExpect(status().isForbidden());
		mvc.perform(put("/api/enseignant/etapes/" + etape.getId() + "/validation").header("Authorization", sami)
				.contentType(MediaType.APPLICATION_JSON).content("{\"accepte\":true,\"commentaire\":\"Bravo\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.statut", is("VALIDEE")));

		// l'encadrant ajoute une recommandation et planifie une réunion ; l'étudiant les consulte
		mvc.perform(post("/api/enseignant/stages/" + stage.getId() + "/observations").header("Authorization", sami)
				.contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"RECOMMANDATION\",\"contenu\":\"Ajouter des tests\"}"))
				.andExpect(status().isCreated());
		mvc.perform(post("/api/enseignant/stages/" + stage.getId() + "/reunions").header("Authorization", sami)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dateHeure\":\"" + java.time.LocalDateTime.now().plusDays(2).withNano(0) + "\",\"lieu\":\"B12\",\"ordreDuJour\":\"Point\"}"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.statut", is("PLANIFIEE")));

		mvc.perform(get("/api/etudiant/observations").header("Authorization", etudiant))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].auteurNom", is("Sami Ben Salah")));
		mvc.perform(get("/api/etudiant/stage").header("Authorization", etudiant))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.stage.avancementGlobal", is(100)))
				.andExpect(jsonPath("$.reunions", hasSize(1)));
	}

	@Test
	void etudiantDeposeUnLivrable() throws Exception {
		String etudiant = bearer("yassine@iit.tn", "etu123");
		mvc.perform(post("/api/etudiant/stages/" + stage.getId() + "/livrables").header("Authorization", etudiant)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"titre\":\"Rapport\",\"lien\":\"https://git.example/rapport\",\"etapeId\":" + etape.getId() + "}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.etapeTitre", is("Conception")));
		mvc.perform(post("/api/etudiant/stages/" + stage.getId() + "/livrables").header("Authorization", etudiant)
				.contentType(MediaType.APPLICATION_JSON).content("{\"titre\":\"\"}"))
				.andExpect(status().isBadRequest());
	}
}
