package spring.stages.controller.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import spring.stages.model.EtapeStage;
import spring.stages.model.Observation;
import spring.stages.model.Reunion;
import spring.stages.service.EtapeService;
import spring.stages.service.EtudiantService;
import spring.stages.service.ObservationService;
import spring.stages.service.ReunionService;
import spring.stages.service.StageService;
import spring.stages.web.form.EtapeForm;
import spring.stages.web.form.ObservationForm;
import spring.stages.web.form.ReunionForm;
import spring.stages.web.form.ValidationForm;

/**
 * Enseignant encadrant : étudiants affectés, réunions de suivi, observations et validation des étapes.
 * L'enseignant est identifié par la session ({@code auth.getName()} = email) ; les services vérifient
 * qu'il n'agit que sur les stages de ses propres étudiants.
 */
@Controller
@RequestMapping("/enseignant")
public class EnseignantController {

	@Autowired
	private EtudiantService etudiantService;
	@Autowired
	private StageService stageService;
	@Autowired
	private EtapeService etapeService;
	@Autowired
	private ReunionService reunionService;
	@Autowired
	private ObservationService observationService;
	@Autowired
	private SuiviPageHelper suiviHelper;

	private String versStage(Long stageId) {
		return "redirect:/enseignant/stages/" + stageId;
	}

	// ------------------------------------------------------------ consultation

	@GetMapping
	public String accueil(Authentication auth, Model model) {
		model.addAttribute("etapesAValider", etapeService.findAValider(auth.getName()));
		model.addAttribute("reunions", reunionService.findProchaines(auth.getName()));
		model.addAttribute("nbEtudiants", etudiantService.findByEncadrant(auth.getName()).size());
		model.addAttribute("nbStages", stageService.findByEncadrant(auth.getName()).size());
		return "enseignant/accueil";
	}

	@GetMapping("/etudiants")
	public String etudiants(Authentication auth, Model model) {
		model.addAttribute("etudiants", etudiantService.findByEncadrant(auth.getName()));
		return "enseignant/etudiants";
	}

	@GetMapping("/stages")
	public String stages(Authentication auth, Model model) {
		model.addAttribute("stages", stageService.findByEncadrant(auth.getName()));
		return "enseignant/stages";
	}

	@GetMapping("/stages/{id}")
	public String suivi(@PathVariable Long id, Authentication auth, Model model) {
		return suiviHelper.preparer(model, stageService.getPourEnseignant(id, auth.getName()), "ENSEIGNANT");
	}

	// ------------------------------------------------------------ étapes de progression

	@PostMapping("/stages/{id}/etapes")
	public String ajouterEtape(@PathVariable Long id, @Valid @ModelAttribute EtapeForm form, BindingResult result,
			Authentication auth, RedirectAttributes ra) {
		if (result.hasErrors()) {
			ra.addFlashAttribute("erreur", SuiviPageHelper.premiereErreur(result));
		} else {
			etapeService.ajouterPourEnseignant(id, auth.getName(), form.toEntity());
			ra.addFlashAttribute("succes", "Étape ajoutée.");
		}
		return versStage(id);
	}

	@PostMapping("/etapes/{id}/supprimer")
	public String supprimerEtape(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
		Long stageId = etapeService.findById(id).getStage().getId();
		etapeService.supprimerPourEnseignant(id, auth.getName());
		ra.addFlashAttribute("succes", "Étape supprimée.");
		return versStage(stageId);
	}

	/** Valide (accepte = true) ou refuse (accepte = false) une étape soumise par l'étudiant. */
	@PostMapping("/etapes/{id}/validation")
	public String validerEtape(@PathVariable Long id, @Valid @ModelAttribute ValidationForm form, BindingResult result,
			Authentication auth, RedirectAttributes ra) {
		EtapeStage etape = etapeService.findById(id);
		Long stageId = etape.getStage().getId();
		if (result.hasErrors()) {
			ra.addFlashAttribute("erreur", SuiviPageHelper.premiereErreur(result));
			return versStage(stageId);
		}
		etapeService.valider(id, auth.getName(), form.isAccepte(), form.getCommentaire());
		ra.addFlashAttribute("succes", form.isAccepte() ? "Étape validée." : "Étape refusée : l'étudiant devra la reprendre.");
		return versStage(stageId);
	}

	// ------------------------------------------------------------ réunions de suivi

	@PostMapping("/stages/{id}/reunions")
	public String planifierReunion(@PathVariable Long id, @Valid @ModelAttribute ReunionForm form, BindingResult result,
			Authentication auth, RedirectAttributes ra) {
		if (result.hasErrors()) {
			ra.addFlashAttribute("erreur", SuiviPageHelper.premiereErreur(result));
		} else {
			reunionService.planifier(id, auth.getName(), form.toEntity());
			ra.addFlashAttribute("succes", "Réunion planifiée.");
		}
		return versStage(id);
	}

	@GetMapping("/reunions/{id}/modifier")
	public String modifierReunion(@PathVariable Long id, Authentication auth, Model model) {
		Reunion reunion = reunionService.findById(id);
		stageService.getPourEnseignant(reunion.getStage().getId(), auth.getName());
		model.addAttribute("reunion", reunion);
		model.addAttribute("form", ReunionForm.from(reunion));
		model.addAttribute("statuts", spring.stages.model.StatutReunion.values());
		return "enseignant/reunion-form";
	}

	@PostMapping("/reunions/{id}")
	public String enregistrerReunion(@PathVariable Long id, @Valid @ModelAttribute("form") ReunionForm form,
			BindingResult result, Authentication auth, Model model, RedirectAttributes ra) {
		Reunion reunion = reunionService.findById(id);
		Long stageId = reunion.getStage().getId();
		if (result.hasErrors()) {
			model.addAttribute("reunion", reunion);
			model.addAttribute("statuts", spring.stages.model.StatutReunion.values());
			return "enseignant/reunion-form";
		}
		reunionService.modifier(id, auth.getName(), form.toEntity());
		ra.addFlashAttribute("succes", "Réunion mise à jour.");
		return versStage(stageId);
	}

	@PostMapping("/reunions/{id}/supprimer")
	public String supprimerReunion(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
		Long stageId = reunionService.findById(id).getStage().getId();
		reunionService.supprimer(id, auth.getName());
		ra.addFlashAttribute("succes", "Réunion supprimée.");
		return versStage(stageId);
	}

	// ------------------------------------------------------------ observations et recommandations

	@PostMapping("/stages/{id}/observations")
	public String ajouterObservation(@PathVariable Long id, @Valid @ModelAttribute ObservationForm form,
			BindingResult result, Authentication auth, RedirectAttributes ra) {
		if (result.hasErrors()) {
			ra.addFlashAttribute("erreur", SuiviPageHelper.premiereErreur(result));
		} else {
			observationService.ajouter(id, auth.getName(), form.getType(), form.getContenu());
			ra.addFlashAttribute("succes", "Observation ajoutée.");
		}
		return versStage(id);
	}

	@PostMapping("/observations/{id}/supprimer")
	public String supprimerObservation(@PathVariable Long id, @org.springframework.web.bind.annotation.RequestParam Long stageId,
			Authentication auth, RedirectAttributes ra) {
		observationService.supprimer(id, auth.getName());
		ra.addFlashAttribute("succes", "Observation supprimée.");
		return versStage(stageId);
	}
}
