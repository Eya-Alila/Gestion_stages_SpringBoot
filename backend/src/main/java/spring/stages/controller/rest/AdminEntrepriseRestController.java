package spring.stages.controller.rest;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import spring.stages.dto.DtoMapper;
import spring.stages.dto.EntrepriseRequest;
import spring.stages.dto.EntrepriseResponse;
import spring.stages.service.EntrepriseService;

/** Administrateur : gestion des entreprises d'accueil. */
@RestController
@RequestMapping("/api/admin/entreprises")
public class AdminEntrepriseRestController {

	@Autowired
	private EntrepriseService entrepriseService;

	@Autowired
	private DtoMapper mapper;

	// GET /api/admin/entreprises
	@GetMapping
	public List<EntrepriseResponse> liste() {
		return entrepriseService.findAll().stream().map(mapper::toResponse).toList();
	}

	// GET /api/admin/entreprises/{id}
	@GetMapping("/{id}")
	public EntrepriseResponse detail(@PathVariable Long id) {
		return mapper.toResponse(entrepriseService.findById(id));
	}

	// POST /api/admin/entreprises
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public EntrepriseResponse creer(@Valid @RequestBody EntrepriseRequest request) {
		return mapper.toResponse(entrepriseService.creer(mapper.toEntity(request)));
	}

	// PUT /api/admin/entreprises/{id}
	@PutMapping("/{id}")
	public EntrepriseResponse modifier(@PathVariable Long id, @Valid @RequestBody EntrepriseRequest request) {
		return mapper.toResponse(entrepriseService.modifier(id, mapper.toEntity(request)));
	}

	// DELETE /api/admin/entreprises/{id}
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimer(@PathVariable Long id) {
		entrepriseService.supprimer(id);
	}
}
