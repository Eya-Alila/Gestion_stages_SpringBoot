package spring.stages.controller.web;

import org.springframework.beans.factory.annotation.Autowired;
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
import spring.stages.exception.BusinessException;
import spring.stages.model.StatutStage;
import spring.stages.service.EntrepriseService;
import spring.stages.service.EtudiantService;
import spring.stages.service.StageService;
import spring.stages.web.form.StageForm;

/** Administrateur : consultation et gestion des stages. */
@Controller
@RequestMapping("/admin/stages")
public class AdminStageController {

	private static final String VUE_FORMULAIRE = "admin/stage-form";

	@Autowired
	private StageService stageService;

	@Autowired
	private EtudiantService etudiantService;

	@Autowired
	private EntrepriseService entrepriseService;

	@Autowired
	private SuiviPageHelper suiviHelper;

	/** Listes de référence nécessaires aux formulaires. */
	private void listesReference(Model model) {
		model.addAttribute("etudiants", etudiantService.findAll());
		model.addAttribute("entreprises", entrepriseService.findAll());
		model.addAttribute("statuts", StatutStage.values());
	}

	@GetMapping
	public String liste(Model model) {
		model.addAttribute("stages", stageService.findAll());
		return "admin/stages";
	}

	@GetMapping("/{id}")
	public String suivi(@PathVariable Long id, Model model) {
		return suiviHelper.preparer(model, stageService.findById(id), "ADMIN");
	}

	@GetMapping("/nouveau")
	public String nouveau(Model model) {
		listesReference(model);
		model.addAttribute("form", new StageForm());
		return VUE_FORMULAIRE;
	}

	@GetMapping("/{id}/modifier")
	public String modifier(@PathVariable Long id, Model model) {
		listesReference(model);
		model.addAttribute("form", StageForm.from(stageService.findById(id)));
		return VUE_FORMULAIRE;
	}

	@PostMapping
	public String enregistrer(@Valid @ModelAttribute("form") StageForm form, BindingResult result, Model model,
			RedirectAttributes ra) {
		boolean creation = form.getId() == null;
		if (creation && form.getEtudiantId() == null) {
			result.rejectValue("etudiantId", "obligatoire", "L'étudiant est obligatoire");
		}
		if (result.hasErrors()) {
			listesReference(model);
			return VUE_FORMULAIRE;
		}
		try {
			if (creation) {
				stageService.creer(form.getEtudiantId(), form.getEntrepriseId(), form.toEntity());
			} else {
				stageService.modifier(form.getId(), form.getEntrepriseId(), form.toEntity());
			}
		} catch (BusinessException ex) {
			listesReference(model);
			model.addAttribute("erreur", ex.getMessage());
			return VUE_FORMULAIRE;
		}
		ra.addFlashAttribute("succes", creation ? "Stage créé." : "Stage modifié.");
		return "redirect:/admin/stages";
	}

	@PostMapping("/{id}/supprimer")
	public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
		stageService.supprimer(id);
		ra.addFlashAttribute("succes", "Stage supprimé.");
		return "redirect:/admin/stages";
	}
}
