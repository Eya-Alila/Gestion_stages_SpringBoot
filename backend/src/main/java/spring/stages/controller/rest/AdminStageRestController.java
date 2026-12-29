package spring.stages.controller.rest;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
import spring.stages.dto.OnCreate;
import spring.stages.dto.StageRequest;
import spring.stages.dto.StageResponse;
import spring.stages.dto.StatutStageRequest;
import spring.stages.dto.SuiviStageResponse;
import spring.stages.service.StageService;
import spring.stages.service.StatistiqueService;
import spring.stages.service.StatistiquesStages;

/** Administrateur : consultation et gestion des stages, statistiques. */
@RestController
@RequestMapping("/api/admin")
public class AdminStageRestController {

	@Autowired
	private StageService stageService;

	@Autowired
	private StatistiqueService statistiqueService;

	@Autowired
	private SuiviStageAssembler assembler;

	@Autowired
	private DtoMapper mapper;

	// GET /api/admin/stages
	@GetMapping("/stages")
	public List<StageResponse> liste() {
		return stageService.findAll().stream().map(mapper::toResponse).toList();
	}

	// GET /api/admin/stages/{id}
	@GetMapping("/stages/{id}")
	public StageResponse detail(@PathVariable Long id) {
		return mapper.toResponse(stageService.findById(id));
	}

	// GET /api/admin/stages/{id}/suivi : étapes, livrables, réunions et observations
	@GetMapping("/stages/{id}/suivi")
	public SuiviStageResponse suivi(@PathVariable Long id) {
		return assembler.assembler(stageService.findById(id));
	}

	// POST /api/admin/stages
	@PostMapping("/stages")
	@ResponseStatus(HttpStatus.CREATED)
	public StageResponse creer(@Validated({ Default.class, OnCreate.class }) @RequestBody StageRequest request) {
		return mapper.toResponse(stageService.creer(request.etudiantId(), request.entrepriseId(), mapper.toEntity(request)));
	}

	// PUT /api/admin/stages/{id}
	@PutMapping("/stages/{id}")
	public StageResponse modifier(@PathVariable Long id, @Valid @RequestBody StageRequest request) {
		return mapper.toResponse(stageService.modifier(id, request.entrepriseId(), mapper.toEntity(request)));
	}

	// PATCH /api/admin/stages/{id}/statut
	@PatchMapping("/stages/{id}/statut")
	public StageResponse changerStatut(@PathVariable Long id, @Valid @RequestBody StatutStageRequest request) {
		return mapper.toResponse(stageService.changerStatut(id, request.statut()));
	}

	// DELETE /api/admin/stages/{id}
	@DeleteMapping("/stages/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimer(@PathVariable Long id) {
		stageService.supprimer(id);
	}

	// GET /api/admin/statistiques
	@GetMapping("/statistiques")
	public StatistiquesStages statistiques() {
		return statistiqueService.calculer();
	}
}
