package spring.stages.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import spring.stages.model.Livrable;

/** Dépôt d'un livrable (informations ou lien) par l'étudiant. */
public class LivrableForm
{
	@NotBlank(message = "Le titre du livrable est obligatoire")
	@Size(max = 120, message = "120 caractères maximum")
	private String titre;

	@Size(max = 1000, message = "1000 caractères maximum")
	private String description;

	@Size(max = 500, message = "500 caractères maximum")
	private String lien;

	private Long etapeId;

	public LivrableForm() {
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

	public String getLien() {
		return lien;
	}

	public void setLien(String lien) {
		this.lien = lien;
	}

	public Long getEtapeId() {
		return etapeId;
	}

	public void setEtapeId(Long etapeId) {
		this.etapeId = etapeId;
	}

	public Livrable toEntity() {
		return new Livrable(titre, description, lien);
	}

}
