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
import spring.stages.dto.AffectationRequest;
import spring.stages.dto.DtoMapper;
import spring.stages.dto.EtudiantRequest;
import spring.stages.dto.EtudiantResponse;
import spring.stages.dto.OnCreate;
import spring.stages.service.EtudiantService;

/** Administrateur : gestion des étudiants et affectation des encadrants. */
@RestController
@RequestMapping("/api/admin/etudiants")
public class AdminEtudiantRestController {

	@Autowired
	private EtudiantService etudiantService;

	@Autowired
	private DtoMapper mapper;

	// GET /api/admin/etudiants
	@GetMapping
	public List<EtudiantResponse> liste() {
		return etudiantService.findAll().stream().map(mapper::toResponse).toList();
	}

	// GET /api/admin/etudiants/{id}
	@GetMapping("/{id}")
	public EtudiantResponse detail(@PathVariable Long id) {
		return mapper.toResponse(etudiantService.findById(id));
	}

	// POST /api/admin/etudiants
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public EtudiantResponse creer(@Validated({ Default.class, OnCreate.class }) @RequestBody EtudiantRequest request) {
		return mapper.toResponse(etudiantService.creer(mapper.toEntity(request), request.motDePasse()));
	}

	// PUT /api/admin/etudiants/{id}
	@PutMapping("/{id}")
	public EtudiantResponse modifier(@PathVariable Long id, @Valid @RequestBody EtudiantRequest request) {
		return mapper.toResponse(etudiantService.modifier(id, mapper.toEntity(request), request.motDePasse()));
	}

	// DELETE /api/admin/etudiants/{id}
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimer(@PathVariable Long id) {
		etudiantService.supprimer(id);
	}

	// PUT /api/admin/etudiants/{id}/encadrant : affecter (ou retirer) l'enseignant encadrant
	@PutMapping("/{id}/encadrant")
	public EtudiantResponse affecter(@PathVariable Long id, @RequestBody AffectationRequest request) {
		return mapper.toResponse(etudiantService.affecterEncadrant(id, request.enseignantId()));
	}
}
