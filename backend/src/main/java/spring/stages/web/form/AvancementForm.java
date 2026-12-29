package spring.stages.web.form;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Déclaration d'avancement d'une étape par l'étudiant. */
public class AvancementForm
{
	@Min(value = 0, message = "L'avancement minimum est 0 %")
	@Max(value = 100, message = "L'avancement maximum est 100 %")
	private int avancement;

	@Size(max = 1000, message = "1000 caractères maximum")
	private String commentaire;

	private boolean soumettre;

	public AvancementForm() {
	}

	public int getAvancement() {
		return avancement;
	}

	public void setAvancement(int avancement) {
		this.avancement = avancement;
	}

	public String getCommentaire() {
		return commentaire;
	}

	public void setCommentaire(String commentaire) {
		this.commentaire = commentaire;
	}

	public boolean isSoumettre() {
		return soumettre;
	}

	public void setSoumettre(boolean soumettre) {
		this.soumettre = soumettre;
	}

}
