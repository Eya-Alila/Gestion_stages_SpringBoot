package spring.stages.controller.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;

import spring.stages.model.Stage;
import spring.stages.service.EtapeService;
import spring.stages.service.LivrableService;
import spring.stages.service.ObservationService;
import spring.stages.service.ReunionService;
import spring.stages.web.form.EtapeForm;
import spring.stages.web.form.LivrableForm;
import spring.stages.web.form.ObservationForm;
import spring.stages.web.form.ReunionForm;

/** Prépare le modèle de la page de suivi d'un stage (la même vue sert les trois rôles). */
@Component
class SuiviPageHelper {

	@Autowired
	private EtapeService etapeService;
	@Autowired
	private LivrableService livrableService;
	@Autowired
	private ReunionService reunionService;
	@Autowired
	private ObservationService observationService;

	/** @param role ADMIN (lecture seule), ENSEIGNANT (encadrement) ou ETUDIANT (déclaration d'avancement) */
	String preparer(Model model, Stage stage, String role) {
		Long id = stage.getId();
		model.addAttribute("stage", stage);
		model.addAttribute("etapes", etapeService.findByStage(id));
		model.addAttribute("livrables", livrableService.findByStage(id));
		model.addAttribute("reunions", reunionService.findByStage(id));
		model.addAttribute("observations", observationService.findByStage(id));
		model.addAttribute("roleSuivi", role);
		model.addAttribute("stageActif", stage.getStatut().name().equals("PLANIFIE") || stage.getStatut().name().equals("EN_COURS"));
		model.addAttribute("etapeForm", new EtapeForm());
		model.addAttribute("livrableForm", new LivrableForm());
		model.addAttribute("reunionForm", new ReunionForm());
		model.addAttribute("observationForm", new ObservationForm());
		return "suivi";
	}

	/** Premier message d'erreur de validation, pour l'afficher après une redirection. */
	static String premiereErreur(BindingResult result) {
		var erreur = result.getAllErrors().get(0);
		return erreur.getDefaultMessage();
	}
}
