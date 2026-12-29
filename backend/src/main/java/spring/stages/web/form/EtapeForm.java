package spring.stages.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import spring.stages.model.EtapeStage;

/** Ajout d'une étape de progression par l'encadrant. */
public class EtapeForm
{
	@NotBlank(message = "Le titre de l'étape est obligatoire")
	@Size(max = 120, message = "120 caractères maximum")
	private String titre;

	@Size(max = 1000, message = "1000 caractères maximum")
	private String description;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate dateEcheance;

	public EtapeForm() {
	}

	public String getTitre() {
		return titre;
	}

	public void setTitre(String titre) {
		this.titre = titre;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public LocalDate getDateEcheance() {
		return dateEcheance;
	}

	public void setDateEcheance(LocalDate dateEcheance) {
		this.dateEcheance = dateEcheance;
	}

	public EtapeStage toEntity() {
		return new EtapeStage(titre, description, dateEcheance);
	}

}
