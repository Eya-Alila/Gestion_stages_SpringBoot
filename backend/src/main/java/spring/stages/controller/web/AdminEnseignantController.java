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
import spring.stages.service.EnseignantService;
import spring.stages.service.EtudiantService;
import spring.stages.web.form.EnseignantForm;

/** Administrateur : gestion des enseignants. */
@Controller
@RequestMapping("/admin/enseignants")
public class AdminEnseignantController {

	private static final String VUE_FORMULAIRE = "admin/enseignant-form";

	@Autowired
	private EnseignantService enseignantService;

	@Autowired
	private EtudiantService etudiantService;

	@GetMapping
	public String liste(Model model) {
		model.addAttribute("enseignants", enseignantService.findAll());
		return "admin/enseignants";
	}

	@GetMapping("/nouveau")
	public String nouveau(Model model) {
		model.addAttribute("form", new EnseignantForm());
		return VUE_FORMULAIRE;
	}

	@GetMapping("/{id}/modifier")
	public String modifier(@PathVariable Long id, Model model) {
		model.addAttribute("form", EnseignantForm.from(enseignantService.findById(id)));
		return VUE_FORMULAIRE;
	}

	/** Etudiants affectés à un enseignant. */
	@GetMapping("/{id}/etudiants")
	public String etudiants(@PathVariable Long id, Model model) {
		var enseignant = enseignantService.findById(id);
		model.addAttribute("enseignant", enseignant);
		model.addAttribute("etudiants", etudiantService.findByEncadrant(enseignant.getEmail()));
		return "admin/enseignant-etudiants";
	}

	@PostMapping
	public String enregistrer(@Valid @ModelAttribute("form") EnseignantForm form, BindingResult result, Model model,
			RedirectAttributes ra) {
		boolean creation = form.getId() == null;
		if (creation && (form.getMotDePasse() == null || form.getMotDePasse().isBlank())) {
			result.rejectValue("motDePasse", "obligatoire", "Le mot de passe est obligatoire");
		}
		if (form.getMotDePasse() != null && !form.getMotDePasse().isBlank() && form.getMotDePasse().length() < 6) {
			result.rejectValue("motDePasse", "trop.court", "Le mot de passe doit contenir au moins 6 caractères");
		}
		if (result.hasErrors()) {
			return VUE_FORMULAIRE;
		}
		try {
			if (creation) {
				enseignantService.creer(form.toEntity(), form.getMotDePasse());
			} else {
				enseignantService.modifier(form.getId(), form.toEntity(), form.getMotDePasse());
			}
		} catch (BusinessException ex) {
			model.addAttribute("erreur", ex.getMessage());
			return VUE_FORMULAIRE;
		}
		ra.addFlashAttribute("succes", creation ? "Enseignant créé." : "Enseignant modifié.");
		return "redirect:/admin/enseignants";
	}

	@PostMapping("/{id}/supprimer")
	public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
		enseignantService.supprimer(id);
		ra.addFlashAttribute("succes", "Enseignant supprimé.");
		return "redirect:/admin/enseignants";
	}
}
