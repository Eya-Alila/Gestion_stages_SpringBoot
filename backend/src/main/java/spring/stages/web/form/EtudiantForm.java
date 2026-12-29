package spring.stages.web.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import spring.stages.model.Etudiant;

/** Formulaire de création / modification d'un étudiant. */
public class EtudiantForm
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

	@NotBlank(message = "Le numéro étudiant est obligatoire")
	@Size(max = 20, message = "20 caractères maximum")
	private String numeroEtudiant;

	@Size(max = 50, message = "50 caractères maximum")
	private String filiere;

	@Size(max = 30, message = "30 caractères maximum")
	private String niveau;

	public EtudiantForm() {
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

	public String getNumeroEtudiant() {
		return numeroEtudiant;
	}

	public void setNumeroEtudiant(String numeroEtudiant) {
		this.numeroEtudiant = numeroEtudiant;
	}

	public String getFiliere() {
		return filiere;
	}

	public void setFiliere(String filiere) {
		this.filiere = filiere;
	}

	public String getNiveau() {
		return niveau;
	}

	public void setNiveau(String niveau) {
		this.niveau = niveau;
	}

	public static EtudiantForm from(Etudiant e) {
		EtudiantForm f = new EtudiantForm();
		f.id = e.getId();
		f.nom = e.getNom();
		f.prenom = e.getPrenom();
		f.email = e.getEmail();
		f.numeroEtudiant = e.getNumeroEtudiant();
		f.filiere = e.getFiliere();
		f.niveau = e.getNiveau();
		return f;
	}

	public Etudiant toEntity() {
		return new Etudiant(nom, prenom, email, numeroEtudiant, filiere, niveau);
	}

}
