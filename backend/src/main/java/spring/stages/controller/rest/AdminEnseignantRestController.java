package spring.stages.controller.rest;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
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
import jakarta.validation.groups.Default;
import spring.stages.dto.DtoMapper;
import spring.stages.dto.EnseignantRequest;
import spring.stages.dto.EnseignantResponse;
import spring.stages.dto.EtudiantResponse;
import spring.stages.dto.OnCreate;
import spring.stages.service.EnseignantService;
import spring.stages.service.EtudiantService;

/** Administrateur : gestion des enseignants. */
@RestController
@RequestMapping("/api/admin/enseignants")
public class AdminEnseignantRestController {

	@Autowired
	private EnseignantService enseignantService;

	@Autowired
	private EtudiantService etudiantService;

	@Autowired
	private DtoMapper mapper;

	// GET /api/admin/enseignants
	@GetMapping
	public List<EnseignantResponse> liste() {
		return enseignantService.findAll().stream().map(mapper::toResponse).toList();
	}

	// GET /api/admin/enseignants/{id}
	@GetMapping("/{id}")
	public EnseignantResponse detail(@PathVariable Long id) {
		return mapper.toResponse(enseignantService.findById(id));
	}

	// GET /api/admin/enseignants/{id}/etudiants : étudiants affectés à cet enseignant
	@GetMapping("/{id}/etudiants")
	public List<EtudiantResponse> etudiants(@PathVariable Long id) {
		String email = enseignantService.findById(id).getEmail();
		return etudiantService.findByEncadrant(email).stream().map(mapper::toResponse).toList();
	}

	// POST /api/admin/enseignants
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public EnseignantResponse creer(@Validated({ Default.class, OnCreate.class }) @RequestBody EnseignantRequest request) {
		return mapper.toResponse(enseignantService.creer(mapper.toEntity(request), request.motDePasse()));
	}

	// PUT /api/admin/enseignants/{id}
	@PutMapping("/{id}")
	public EnseignantResponse modifier(@PathVariable Long id, @Valid @RequestBody EnseignantRequest request) {
		return mapper.toResponse(enseignantService.modifier(id, mapper.toEntity(request), request.motDePasse()));
	}

	// DELETE /api/admin/enseignants/{id}
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimer(@PathVariable Long id) {
		enseignantService.supprimer(id);
	}
}
