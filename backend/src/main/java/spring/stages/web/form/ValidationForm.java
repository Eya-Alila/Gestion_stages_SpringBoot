package spring.stages.web.form;

import jakarta.validation.constraints.Size;

/** Décision de l'encadrant sur une étape soumise. */
public class ValidationForm
{
	private boolean accepte;

	@Size(max = 1000, message = "1000 caractères maximum")
	private String commentaire;

	public ValidationForm() {
	}

	public boolean isAccepte() {
		return accepte;
	}

	public void setAccepte(boolean accepte) {
		this.accepte = accepte;
	}

	public String getCommentaire() {
		return commentaire;
	}

	public void setCommentaire(String commentaire) {
		this.commentaire = commentaire;
	}

}
