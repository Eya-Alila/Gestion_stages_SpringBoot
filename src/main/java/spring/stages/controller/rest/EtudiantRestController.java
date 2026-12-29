package spring.stages.controller.rest;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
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
import spring.stages.dto.AvancementRequest;
import spring.stages.dto.DtoMapper;
import spring.stages.dto.EtapeResponse;
import spring.stages.dto.LivrableRequest;
import spring.stages.dto.LivrableResponse;
import spring.stages.dto.ObservationResponse;
import spring.stages.dto.StageResponse;
import spring.stages.dto.SuiviStageResponse;
import spring.stages.service.EtapeService;
import spring.stages.service.LivrableService;
import spring.stages.service.ObservationService;
import spring.stages.service.StageService;

/** Étudiant stagiaire : son stage, l'avancement de ses travaux, ses livrables et les observations reçues. */
@RestController
@RequestMapping("/api/etudiant")
public class EtudiantRestController {

	@Autowired
	private StageService stageService;
	@Autowired
	private EtapeService etapeService;
	@Autowired
	private LivrableService livrableService;
	@Autowired
	private ObservationService observationService;
	@Autowired
	private SuiviStageAssembler assembler;
	@Autowired
	private DtoMapper mapper;

	// GET /api/etudiant/stages : tous mes stages
	@GetMapping("/stages")
	public List<StageResponse> stages(Authentication auth) {
		return stageService.findByEtudiant(auth.getName()).stream().map(mapper::toResponse).toList();
	}

	// GET /api/etudiant/stage : informations et suivi de mon stage courant
	@GetMapping("/stage")
	public SuiviStageResponse monStage(Authentication auth) {
		return assembler.assembler(stageService.findStageCourant(auth.getName()));
	}

	// GET /api/etudiant/observations : observations et recommandations de mon encadrant
	@GetMapping("/observations")
	public List<ObservationResponse> observations(Authentication auth) {
		Long stageId = stageService.findStageCourant(auth.getName()).getId();
		return observationService.findByStage(stageId).stream().map(mapper::toResponse).toList();
	}

	// PUT /api/etudiant/etapes/{id}/avancement : déclarer l'avancement (et soumettre à validation)
	@PutMapping("/etapes/{id}/avancement")
	public EtapeResponse declarerAvancement(@PathVariable Long id, @Valid @RequestBody AvancementRequest request,
			Authentication auth) {
		return mapper.toResponse(etapeService.declarerAvancement(id, auth.getName(), request.avancement(),
				request.commentaire(), request.soumettre()));
	}

	// POST /api/etudiant/stages/{id}/livrables : déposer un livrable (informations ou lien)
	@PostMapping("/stages/{id}/livrables")
	@ResponseStatus(HttpStatus.CREATED)
	public LivrableResponse deposerLivrable(@PathVariable Long id, @Valid @RequestBody LivrableRequest request,
			Authentication auth) {
		return mapper.toResponse(livrableService.deposer(id, auth.getName(), mapper.toEntity(request), request.etapeId()));
	}

	// DELETE /api/etudiant/livrables/{id}
	@DeleteMapping("/livrables/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimerLivrable(@PathVariable Long id, Authentication auth) {
		livrableService.supprimer(id, auth.getName());
	}
}
