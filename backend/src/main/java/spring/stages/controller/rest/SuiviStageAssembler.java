package spring.stages.controller.rest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import spring.stages.dto.DtoMapper;
import spring.stages.dto.SuiviStageResponse;
import spring.stages.model.Stage;
import spring.stages.service.EtapeService;
import spring.stages.service.LivrableService;
import spring.stages.service.ObservationService;
import spring.stages.service.ReunionService;

/** Assemble la vue complète d'un stage (étapes, livrables, réunions, observations) pour les trois rôles. */
@Component
class SuiviStageAssembler {

	@Autowired
	private EtapeService etapeService;
	@Autowired
	private LivrableService livrableService;
	@Autowired
	private ReunionService reunionService;
	@Autowired
	private ObservationService observationService;
	@Autowired
	private DtoMapper mapper;

	SuiviStageResponse assembler(Stage stage) {
		Long id = stage.getId();
		return mapper.toSuivi(stage, etapeService.findByStage(id), livrableService.findByStage(id),
				reunionService.findByStage(id), observationService.findByStage(id));
	}
}
