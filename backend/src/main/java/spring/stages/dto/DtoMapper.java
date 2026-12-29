package spring.stages.dto;

import java.util.List;

import org.springframework.stereotype.Component;

import spring.stages.model.Enseignant;
import spring.stages.model.Entreprise;
import spring.stages.model.EtapeStage;
import spring.stages.model.Etudiant;
import spring.stages.model.Livrable;
import spring.stages.model.Observation;
import spring.stages.model.Reunion;
import spring.stages.model.Stage;

/**
 * Conversions entités ⇄ DTO. Les entités ne sont jamais exposées par l'API (pas de boucles
 * de sérialisation, pas de mot de passe) : la couche REST n'échange que des DTO.
 */
@Component
public class DtoMapper {

	// ---------------------------------------------------------------- DTO -> entités

	public Etudiant toEntity(EtudiantRequest r) {
		Etudiant e = new Etudiant(r.nom(), r.prenom(), r.email(), r.numeroEtudiant(), r.filiere(), r.niveau());
		return e;
	}

	public Enseignant toEntity(EnseignantRequest r) {
		return new Enseignant(r.nom(), r.prenom(), r.email(), r.departement(), r.specialite());
	}

	public Entreprise toEntity(EntrepriseRequest r) {
		Entreprise e = new Entreprise(r.nom(), r.secteur(), r.adresse(), r.ville(), r.email(), r.telephone());
		e.setSiteWeb(r.siteWeb());
		return e;
	}

	public Stage toEntity(StageRequest r) {
		Stage s = new Stage(r.sujet(), r.description(), r.dateDebut(), r.dateFin());
		s.setTuteurNom(r.tuteurNom());
		s.setTuteurEmail(r.tuteurEmail());
		s.setStatut(r.statut());
		return s;
	}

	public EtapeStage toEntity(EtapeRequest r) {
		return new EtapeStage(r.titre(), r.description(), r.dateEcheance());
	}

	public Livrable toEntity(LivrableRequest r) {
		return new Livrable(r.titre(), r.description(), r.lien());
	}

	public Reunion toEntity(ReunionRequest r) {
		Reunion reunion = new Reunion(r.dateHeure(), r.lieu(), r.ordreDuJour());
		reunion.setCompteRendu(r.compteRendu());
		reunion.setStatut(r.statut());
		return reunion;
	}

	// ---------------------------------------------------------------- entités -> DTO

	public EtudiantResponse toResponse(Etudiant e) {
		Enseignant enc = e.getEncadrant();
		return new EtudiantResponse(e.getId(), e.getNom(), e.getPrenom(), e.getEmail(), e.getNumeroEtudiant(),
				e.getFiliere(), e.getNiveau(), enc == null ? null : enc.getId(), enc == null ? null : enc.getNomComplet());
	}

	public EnseignantResponse toResponse(Enseignant e) {
		return new EnseignantResponse(e.getId(), e.getNom(), e.getPrenom(), e.getEmail(), e.getDepartement(),
				e.getSpecialite(), e.getEtudiants().size());
	}

	public EntrepriseResponse toResponse(Entreprise e) {
		return new EntrepriseResponse(e.getId(), e.getNom(), e.getSecteur(), e.getAdresse(), e.getVille(), e.getEmail(),
				e.getTelephone(), e.getSiteWeb());
	}

	public StageResponse toResponse(Stage s) {
		Enseignant enc = s.getEncadrant();
		return new StageResponse(s.getId(), s.getSujet(), s.getDescription(), s.getDateDebut(), s.getDateFin(),
				s.getStatut(), s.getStatut().getLibelle(), s.getTuteurNom(), s.getTuteurEmail(), s.getEtudiant().getId(),
				s.getEtudiant().getNomComplet(), s.getEntreprise().getId(), s.getEntreprise().getNom(),
				enc == null ? null : enc.getId(), enc == null ? null : enc.getNomComplet(), s.getAvancementGlobal());
	}

	public EtapeResponse toResponse(EtapeStage e) {
		return new EtapeResponse(e.getId(), e.getStage().getId(), e.getTitre(), e.getDescription(), e.getDateEcheance(),
				e.getStatut(), e.getStatut().getLibelle(), e.getAvancement(), e.getCommentaireEtudiant(),
				e.getCommentaireEnseignant(), e.getDateDeclaration(), e.getDateValidation());
	}

	public LivrableResponse toResponse(Livrable l) {
		EtapeStage etape = l.getEtape();
		return new LivrableResponse(l.getId(), l.getStage().getId(), l.getTitre(), l.getDescription(), l.getLien(),
				l.getDateDepot(), etape == null ? null : etape.getId(), etape == null ? null : etape.getTitre());
	}

	public ReunionResponse toResponse(Reunion r) {
		return new ReunionResponse(r.getId(), r.getStage().getId(), r.getDateHeure(), r.getLieu(), r.getOrdreDuJour(),
				r.getCompteRendu(), r.getStatut(), r.getStatut().getLibelle());
	}

	public ObservationResponse toResponse(Observation o) {
		return new ObservationResponse(o.getId(), o.getStage().getId(), o.getType(), o.getType().getLibelle(),
				o.getContenu(), o.getDateCreation(), o.getAuteur().getNomComplet());
	}

	public SuiviStageResponse toSuivi(Stage stage, List<EtapeStage> etapes, List<Livrable> livrables, List<Reunion> reunions,
			List<Observation> observations) {
		return new SuiviStageResponse(toResponse(stage), etapes.stream().map(this::toResponse).toList(),
				livrables.stream().map(this::toResponse).toList(), reunions.stream().map(this::toResponse).toList(),
				observations.stream().map(this::toResponse).toList());
	}
}
