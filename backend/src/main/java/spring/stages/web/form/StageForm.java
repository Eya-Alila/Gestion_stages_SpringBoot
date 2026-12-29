package spring.stages.web.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import spring.stages.model.Stage;
import spring.stages.model.StatutStage;

/** Formulaire de création / modification d'un stage. */
public class StageForm
{
	private Long id;

	private Long etudiantId;

	@NotNull(message = "L'entreprise est obligatoire")
	private Long entrepriseId;

	@NotBlank(message = "Le sujet est obligatoire")
	@Size(max = 150, message = "150 caractères maximum")
	private String sujet;

	@Size(max = 2000, message = "2000 caractères maximum")
	private String description;

	@NotNull(message = "La date de début est obligatoire")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate dateDebut;

	@NotNull(message = "La date de fin est obligatoire")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate dateFin;

	@Size(max = 100, message = "100 caractères maximum")
	private String tuteurNom;

	@Email(message = "Email invalide")
	@Size(max = 100, message = "100 caractères maximum")
	private String tuteurEmail;

	private StatutStage statut = StatutStage.PLANIFIE;

	public StageForm() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getEtudiantId() {
		return etudiantId;
	}

	public void setEtudiantId(Long etudiantId) {
		this.etudiantId = etudiantId;
	}

	public Long getEntrepriseId() {
		return entrepriseId;
	}

	public void setEntrepriseId(Long entrepriseId) {
		this.entrepriseId = entrepriseId;
	}

	public String getSujet() {
		return sujet;
	}

	public void setSujet(String sujet) {
		this.sujet = sujet;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public LocalDate getDateDebut() {
		return dateDebut;
	}

	public void setDateDebut(LocalDate dateDebut) {
		this.dateDebut = dateDebut;
	}

	public LocalDate getDateFin() {
		return dateFin;
	}

	public void setDateFin(LocalDate dateFin) {
		this.dateFin = dateFin;
	}

	public String getTuteurNom() {
		return tuteurNom;
	}

	public void setTuteurNom(String tuteurNom) {
		this.tuteurNom = tuteurNom;
	}

	public String getTuteurEmail() {
		return tuteurEmail;
	}

	public void setTuteurEmail(String tuteurEmail) {
		this.tuteurEmail = tuteurEmail;
	}

	public StatutStage getStatut() {
		return statut;
	}

	public void setStatut(StatutStage statut) {
		this.statut = statut;
	}

	public static StageForm from(Stage s) {
		StageForm f = new StageForm();
		f.id = s.getId();
		f.etudiantId = s.getEtudiant().getId();
		f.entrepriseId = s.getEntreprise().getId();
		f.sujet = s.getSujet();
		f.description = s.getDescription();
		f.dateDebut = s.getDateDebut();
		f.dateFin = s.getDateFin();
		f.tuteurNom = s.getTuteurNom();
		f.tuteurEmail = s.getTuteurEmail();
		f.statut = s.getStatut();
		return f;
	}

	public Stage toEntity() {
		Stage s = new Stage(sujet, description, dateDebut, dateFin);
		s.setTuteurNom(tuteurNom);
		s.setTuteurEmail(tuteurEmail);
		s.setStatut(statut);
		return s;
	}

}
