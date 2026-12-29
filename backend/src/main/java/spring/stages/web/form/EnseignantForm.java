package spring.stages.web.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import spring.stages.model.Enseignant;

/** Formulaire de création / modification d'un enseignant. */
public class EnseignantForm
{
	private Long id;

	@NotBlank(message = "Le nom est obligatoire")
	@Size(max = 50, message = "50 caractères maximum")
	private String nom;

	@NotBlank(message = "Le prénom est obligatoire")
	@Size(max = 50, message = "50 caractères maximum")
	private String prenom;

	@NotBlank(message = "L'email est obligatoire")
	@Email(message = "Email invalide")
	@Size(max = 100, message = "100 caractères maximum")
	private String email;

	@Size(max = 100, message = "100 caractères maximum")
	private String motDePasse;

	@Size(max = 80, message = "80 caractères maximum")
	private String departement;

	@Size(max = 80, message = "80 caractères maximum")
	private String specialite;

	public EnseignantForm() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getNom() {
		return nom;
	}

	public void setNom(String nom) {
		this.nom = nom;
	}

	public String getPrenom() {
		return prenom;
	}

	public void setPrenom(String prenom) {
		this.prenom = prenom;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getMotDePasse() {
		return motDePasse;
	}

	public void setMotDePasse(String motDePasse) {
		this.motDePasse = motDePasse;
	}

	public String getDepartement() {
		return departement;
	}

	public void setDepartement(String departement) {
		this.departement = departement;
	}

	public String getSpecialite() {
		return specialite;
	}

	public void setSpecialite(String specialite) {
		this.specialite = specialite;
	}

	public static EnseignantForm from(Enseignant e) {
		EnseignantForm f = new EnseignantForm();
		f.id = e.getId();
		f.nom = e.getNom();
		f.prenom = e.getPrenom();
		f.email = e.getEmail();
		f.departement = e.getDepartement();
		f.specialite = e.getSpecialite();
		return f;
	}

	public Enseignant toEntity() {
		return new Enseignant(nom, prenom, email, departement, specialite);
	}

}
