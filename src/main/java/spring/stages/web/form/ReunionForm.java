package spring.stages.web.form;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import spring.stages.model.Reunion;
import spring.stages.model.StatutReunion;

/** Planification / mise à jour d'une réunion de suivi. */
public class ReunionForm
{
	@NotNull(message = "La date et l'heure sont obligatoires")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
	private LocalDateTime dateHeure;

	@Size(max = 150, message = "150 caractères maximum")
	private String lieu;

	@Size(max = 1000, message = "1000 caractères maximum")
	private String ordreDuJour;

	@Size(max = 2000, message = "2000 caractères maximum")
	private String compteRendu;

	private StatutReunion statut = StatutReunion.PLANIFIEE;

	public ReunionForm() {
	}

	public LocalDateTime getDateHeure() {
		return dateHeure;
	}

	public void setDateHeure(LocalDateTime dateHeure) {
		this.dateHeure = dateHeure;
	}

	public String getLieu() {
		return lieu;
	}

	public void setLieu(String lieu) {
		this.lieu = lieu;
	}

	public String getOrdreDuJour() {
		return ordreDuJour;
	}

	public void setOrdreDuJour(String ordreDuJour) {
		this.ordreDuJour = ordreDuJour;
	}

	public String getCompteRendu() {
		return compteRendu;
	}

	public void setCompteRendu(String compteRendu) {
		this.compteRendu = compteRendu;
	}

	public StatutReunion getStatut() {
		return statut;
	}

	public void setStatut(StatutReunion statut) {
		this.statut = statut;
	}

	public static ReunionForm from(Reunion r) {
		ReunionForm f = new ReunionForm();
		f.dateHeure = r.getDateHeure();
		f.lieu = r.getLieu();
		f.ordreDuJour = r.getOrdreDuJour();
		f.compteRendu = r.getCompteRendu();
		f.statut = r.getStatut();
		return f;
	}

	public Reunion toEntity() {
		Reunion r = new Reunion(dateHeure, lieu, ordreDuJour);
		r.setCompteRendu(compteRendu);
		r.setStatut(statut);
		return r;
	}

}
