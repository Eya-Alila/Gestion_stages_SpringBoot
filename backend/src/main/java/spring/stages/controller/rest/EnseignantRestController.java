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
import spring.stages.dto.DtoMapper;
import spring.stages.dto.EtapeRequest;
import spring.stages.dto.EtapeResponse;
import spring.stages.dto.EtudiantResponse;
import spring.stages.dto.ObservationRequest;
import spring.stages.dto.ObservationResponse;
import spring.stages.dto.ReunionRequest;
import spring.stages.dto.ReunionResponse;
import spring.stages.dto.StageResponse;
import spring.stages.dto.SuiviStageResponse;
import spring.stages.dto.ValidationEtapeRequest;
import spring.stages.service.EtapeService;
import spring.stages.service.EtudiantService;
import spring.stages.service.ObservationService;
import spring.stages.service.ReunionService;
import spring.stages.service.StageService;

/**
 * Enseignant encadrant : étudiants affectés, réunions de suivi, observations et validation des étapes.
 * L'identité vient du jeton JWT ({@code auth.getName()} = email) ; les services vérifient que le
 * stage appartient bien à un étudiant encadré par cet enseignant.
 */
@RestController
@RequestMapping("/api/enseignant")
public class EnseignantRestController {

	@Autowired
	private EtudiantService etudiantService;
	@Autowired
	private StageService stageService;
	@Autowired
	private EtapeService etapeService;
	@Autowired
	private ReunionService reunionService;
	@Autowired
	private ObservationService observationService;
	@Autowired
	private SuiviStageAssembler assembler;
	@Autowired
	private DtoMapper mapper;

	// ------------------------------------------------------------ étudiants et stages

	// GET /api/enseignant/etudiants
	@GetMapping("/etudiants")
	public List<EtudiantResponse> etudiants(Authentication auth) {
		return etudiantService.findByEncadrant(auth.getName()).stream().map(mapper::toResponse).toList();
	}

	// GET /api/enseignant/stages
	@GetMapping("/stages")
	public List<StageResponse> stages(Authentication auth) {
		return stageService.findByEncadrant(auth.getName()).stream().map(mapper::toResponse).toList();
	}

	// GET /api/enseignant/stages/{id}/suivi
	@GetMapping("/stages/{id}/suivi")
	public SuiviStageResponse suivi(@PathVariable Long id, Authentication auth) {
		return assembler.assembler(stageService.getPourEnseignant(id, auth.getName()));
	}

	// ------------------------------------------------------------ étapes

	// POST /api/enseignant/stages/{id}/etapes
	@PostMapping("/stages/{id}/etapes")
	@ResponseStatus(HttpStatus.CREATED)
	public EtapeResponse ajouterEtape(@PathVariable Long id, @Valid @RequestBody EtapeRequest request, Authentication auth) {
		return mapper.toResponse(etapeService.ajouterPourEnseignant(id, auth.getName(), mapper.toEntity(request)));
	}

	// PUT /api/enseignant/etapes/{id}
	@PutMapping("/etapes/{id}")
	public EtapeResponse modifierEtape(@PathVariable Long id, @Valid @RequestBody EtapeRequest request, Authentication auth) {
		return mapper.toResponse(etapeService.modifierPourEnseignant(id, auth.getName(), mapper.toEntity(request)));
	}

	// DELETE /api/enseignant/etapes/{id}
	@DeleteMapping("/etapes/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimerEtape(@PathVariable Long id, Authentication auth) {
		etapeService.supprimerPourEnseignant(id, auth.getName());
	}

	// GET /api/enseignant/etapes/a-valider : étapes soumises, en attente de décision
	@GetMapping("/etapes/a-valider")
	public List<EtapeResponse> etapesAValider(Authentication auth) {
		return etapeService.findAValider(auth.getName()).stream().map(mapper::toResponse).toList();
	}

	// PUT /api/enseignant/etapes/{id}/validation : valider ou refuser une étape
	@PutMapping("/etapes/{id}/validation")
	public EtapeResponse valider(@PathVariable Long id, @Valid @RequestBody ValidationEtapeRequest request, Authentication auth) {
		return mapper.toResponse(etapeService.valider(id, auth.getName(), request.accepte(), request.commentaire()));
	}

	// ------------------------------------------------------------ réunions de suivi

	// GET /api/enseignant/reunions/prochaines
	@GetMapping("/reunions/prochaines")
	public List<ReunionResponse> prochainesReunions(Authentication auth) {
		return reunionService.findProchaines(auth.getName()).stream().map(mapper::toResponse).toList();
	}

	// GET /api/enseignant/stages/{id}/reunions
	@GetMapping("/stages/{id}/reunions")
	public List<ReunionResponse> reunions(@PathVariable Long id, Authentication auth) {
		stageService.getPourEnseignant(id, auth.getName());
		return reunionService.findByStage(id).stream().map(mapper::toResponse).toList();
	}

	// POST /api/enseignant/stages/{id}/reunions
	@PostMapping("/stages/{id}/reunions")
	@ResponseStatus(HttpStatus.CREATED)
	public ReunionResponse planifierReunion(@PathVariable Long id, @Valid @RequestBody ReunionRequest request, Authentication auth) {
		return mapper.toResponse(reunionService.planifier(id, auth.getName(), mapper.toEntity(request)));
	}

	// PUT /api/enseignant/reunions/{id}
	@PutMapping("/reunions/{id}")
	public ReunionResponse modifierReunion(@PathVariable Long id, @Valid @RequestBody ReunionRequest request, Authentication auth) {
		return mapper.toResponse(reunionService.modifier(id, auth.getName(), mapper.toEntity(request)));
	}

	// DELETE /api/enseignant/reunions/{id}
	@DeleteMapping("/reunions/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimerReunion(@PathVariable Long id, Authentication auth) {
		reunionService.supprimer(id, auth.getName());
	}

	// ------------------------------------------------------------ observations et recommandations

	// POST /api/enseignant/stages/{id}/observations
	@PostMapping("/stages/{id}/observations")
	@ResponseStatus(HttpStatus.CREATED)
	public ObservationResponse ajouterObservation(@PathVariable Long id, @Valid @RequestBody ObservationRequest request,
			Authentication auth) {
		return mapper.toResponse(observationService.ajouter(id, auth.getName(), request.type(), request.contenu()));
	}

	// DELETE /api/enseignant/observations/{id}
	@DeleteMapping("/observations/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimerObservation(@PathVariable Long id, Authentication auth) {
		observationService.supprimer(id, auth.getName());
	}
}
