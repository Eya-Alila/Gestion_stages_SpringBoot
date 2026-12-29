package spring.stages.controller.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import spring.stages.service.StatistiqueService;

/** Administrateur : tableau de bord des stages et statistiques. */
@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

	@Autowired
	private StatistiqueService statistiqueService;

	@GetMapping
	public String dashboard(Model model) {
		model.addAttribute("stats", statistiqueService.calculer());
		return "admin/dashboard";
	}
}
