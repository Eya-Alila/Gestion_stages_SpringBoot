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
import spring.stages.exception.ResourceNotFoundException;
import spring.stages.model.Stage;
import spring.stages.service.EtapeService;
import spring.stages.service.LivrableService;
import spring.stages.service.StageService;
import spring.stages.web.form.AvancementForm;
import spring.stages.web.form.LivrableForm;

/** Etudiant stagiaire : son stage, l'avancement de ses travaux, ses livrables et les observations reçues. */
@Controller
@RequestMapping("/etudiant")
public class EtudiantController {

	@Autowired
	private StageService stageService;
	@Autowired
	private EtapeService etapeService;
	@Autowired
	private LivrableService livrableService;
	@Autowired
	private SuiviPageHelper suiviHelper;

	/** Stage courant de l'étudiant connecté. */
	@GetMapping
	public String monStage(Authentication auth, Model model) {
		Stage stage;
		try {
			stage = stageService.findStageCourant(auth.getName());
		} catch (ResourceNotFoundException ex) {
			return "etudiant/sans-stage";
		}
		return suiviHelper.preparer(model, stage, "ETUDIANT");
	}

	/** Historique : tous les stages de l'étudiant. */
	@GetMapping("/stages")
	public String mesStages(Authentication auth, Model model) {
		model.addAttribute("stages", stageService.findByEtudiant(auth.getName()));
		return "etudiant/stages";
	}

	@GetMapping("/stages/{id}")
	public String unStage(@PathVariable Long id, Authentication auth, Model model) {
		return suiviHelper.preparer(model, stageService.getPourEtudiant(id, auth.getName()), "ETUDIANT");
	}

	/** Déclare l'avancement d'une étape (et la soumet à validation si la case est cochée). */
	@PostMapping("/etapes/{id}/avancement")
	public String declarerAvancement(@PathVariable Long id, @Valid @ModelAttribute AvancementForm form,
			BindingResult result, Authentication auth, RedirectAttributes ra) {
		Long stageId = etapeService.findById(id).getStage().getId();
		if (result.hasErrors()) {
			ra.addFlashAttribute("erreur", SuiviPageHelper.premiereErreur(result));
		} else {
			etapeService.declarerAvancement(id, auth.getName(), form.getAvancement(), form.getCommentaire(), form.isSoumettre());
			ra.addFlashAttribute("succes", form.isSoumettre() ? "Étape soumise à votre encadrant." : "Avancement enregistré.");
		}
		return "redirect:/etudiant/stages/" + stageId;
	}

	@PostMapping("/stages/{id}/livrables")
	public String deposerLivrable(@PathVariable Long id, @Valid @ModelAttribute LivrableForm form, BindingResult result,
			Authentication auth, RedirectAttributes ra) {
		if (result.hasErrors()) {
			ra.addFlashAttribute("erreur", SuiviPageHelper.premiereErreur(result));
		} else {
			livrableService.deposer(id, auth.getName(), form.toEntity(), form.getEtapeId());
			ra.addFlashAttribute("succes", "Livrable déposé.");
		}
		return "redirect:/etudiant/stages/" + id;
	}

	@PostMapping("/livrables/{id}/supprimer")
	public String supprimerLivrable(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
		Long stageId = livrableService.findById(id).getStage().getId();
		livrableService.supprimer(id, auth.getName());
		ra.addFlashAttribute("succes", "Livrable supprimé.");
		return "redirect:/etudiant/stages/" + stageId;
	}
}
