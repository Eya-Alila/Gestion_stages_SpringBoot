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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import spring.stages.exception.BusinessException;
import spring.stages.service.EnseignantService;
import spring.stages.service.EtudiantService;
import spring.stages.web.form.EtudiantForm;

/** Administrateur : gestion des étudiants et affectation de l'enseignant encadrant. */
@Controller
@RequestMapping("/admin/etudiants")
public class AdminEtudiantController {

	private static final String VUE_FORMULAIRE = "admin/etudiant-form";

	@Autowired
	private EtudiantService etudiantService;

	@Autowired
	private EnseignantService enseignantService;

	@GetMapping
	public String liste(Model model) {
		model.addAttribute("etudiants", etudiantService.findAll());
		model.addAttribute("enseignants", enseignantService.findAll());
		return "admin/etudiants";
	}

	@GetMapping("/nouveau")
	public String nouveau(Model model) {
		model.addAttribute("form", new EtudiantForm());
		return VUE_FORMULAIRE;
	}

	@GetMapping("/{id}/modifier")
	public String modifier(@PathVariable Long id, Model model) {
		model.addAttribute("form", EtudiantForm.from(etudiantService.findById(id)));
		return VUE_FORMULAIRE;
	}

	@PostMapping
	public String enregistrer(@Valid @ModelAttribute("form") EtudiantForm form, BindingResult result, Model model,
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
				etudiantService.creer(form.toEntity(), form.getMotDePasse());
			} else {
				etudiantService.modifier(form.getId(), form.toEntity(), form.getMotDePasse());
			}
		} catch (BusinessException ex) {
			model.addAttribute("erreur", ex.getMessage());
			return VUE_FORMULAIRE;
		}
		ra.addFlashAttribute("succes", creation ? "Étudiant créé." : "Étudiant modifié.");
		return "redirect:/admin/etudiants";
	}

	@PostMapping("/{id}/supprimer")
	public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
		etudiantService.supprimer(id);
		ra.addFlashAttribute("succes", "Étudiant supprimé.");
		return "redirect:/admin/etudiants";
	}

	/** Affecte (ou retire, si aucun enseignant n'est choisi) l'enseignant encadrant. */
	@PostMapping("/{id}/encadrant")
	public String affecter(@PathVariable Long id, @RequestParam(required = false) Long enseignantId, RedirectAttributes ra) {
		etudiantService.affecterEncadrant(id, enseignantId);
		ra.addFlashAttribute("succes", enseignantId == null ? "Affectation retirée." : "Enseignant affecté.");
		return "redirect:/admin/etudiants";
	}
}
