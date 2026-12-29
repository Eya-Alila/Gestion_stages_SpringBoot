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
import spring.stages.service.EntrepriseService;
import spring.stages.web.form.EntrepriseForm;

/** Administrateur : gestion des entreprises d'accueil. */
@Controller
@RequestMapping("/admin/entreprises")
public class AdminEntrepriseController {

	private static final String VUE_FORMULAIRE = "admin/entreprise-form";

	@Autowired
	private EntrepriseService entrepriseService;

	@GetMapping
	public String liste(Model model) {
		model.addAttribute("entreprises", entrepriseService.findAll());
		return "admin/entreprises";
	}

	@GetMapping("/nouveau")
	public String nouveau(Model model) {
		model.addAttribute("form", new EntrepriseForm());
		return VUE_FORMULAIRE;
	}

	@GetMapping("/{id}/modifier")
	public String modifier(@PathVariable Long id, Model model) {
		model.addAttribute("form", EntrepriseForm.from(entrepriseService.findById(id)));
		return VUE_FORMULAIRE;
	}

	@PostMapping
	public String enregistrer(@Valid @ModelAttribute("form") EntrepriseForm form, BindingResult result, Model model,
			RedirectAttributes ra) {
		if (result.hasErrors()) {
			return VUE_FORMULAIRE;
		}
		boolean creation = form.getId() == null;
		try {
			if (creation) {
				entrepriseService.creer(form.toEntity());
			} else {
				entrepriseService.modifier(form.getId(), form.toEntity());
			}
		} catch (BusinessException ex) {
			model.addAttribute("erreur", ex.getMessage());
			return VUE_FORMULAIRE;
		}
		ra.addFlashAttribute("succes", creation ? "Entreprise créée." : "Entreprise modifiée.");
		return "redirect:/admin/entreprises";
	}

	@PostMapping("/{id}/supprimer")
	public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
		entrepriseService.supprimer(id);
		ra.addFlashAttribute("succes", "Entreprise supprimée.");
		return "redirect:/admin/entreprises";
	}
}
