package spring.stages.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import spring.stages.model.TypeObservation;

/** Ajout d'une observation ou d'une recommandation par l'encadrant. */
public class ObservationForm
{
	@NotNull(message = "Le type est obligatoire")
	private TypeObservation type = TypeObservation.OBSERVATION;

	@NotBlank(message = "Le contenu est obligatoire")
	@Size(max = 2000, message = "2000 caractères maximum")
	private String contenu;

	public ObservationForm() {
	}

	public TypeObservation getType() {
		return type;
	}

	public void setType(TypeObservation type) {
		this.type = type;
	}

	public String getContenu() {
		return contenu;
	}

	public void setContenu(String contenu) {
		this.contenu = contenu;
	}

}
