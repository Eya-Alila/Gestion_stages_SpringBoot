package spring.stages.web.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import spring.stages.model.Entreprise;

/** Formulaire de création / modification d'une entreprise d'accueil. */
public class EntrepriseForm
{
	private Long id;

	@NotBlank(message = "Le nom est obligatoire")
	@Size(max = 100, message = "100 caractères maximum")
	private String nom;

	@Size(max = 80, message = "80 caractères maximum")
	private String secteur;

	@Size(max = 150, message = "150 caractères maximum")
	private String adresse;

	@Size(max = 60, message = "60 caractères maximum")
	private String ville;

	@Email(message = "Email invalide")
	@Size(max = 100, message = "100 caractères maximum")
	private String email;

	@Size(max = 30, message = "30 caractères maximum")
	private String telephone;

	@Size(max = 150, message = "150 caractères maximum")
	private String siteWeb;

	public EntrepriseForm() {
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

	public String getSecteur() {
		return secteur;
	}

	public void setSecteur(String secteur) {
		this.secteur = secteur;
	}

	public String getAdresse() {
		return adresse;
	}

	public void setAdresse(String adresse) {
		this.adresse = adresse;
	}

	public String getVille() {
		return ville;
	}

	public void setVille(String ville) {
		this.ville = ville;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getTelephone() {
		return telephone;
	}

	public void setTelephone(String telephone) {
		this.telephone = telephone;
	}

	public String getSiteWeb() {
		return siteWeb;
	}

	public void setSiteWeb(String siteWeb) {
		this.siteWeb = siteWeb;
	}

	public static EntrepriseForm from(Entreprise e) {
		EntrepriseForm f = new EntrepriseForm();
		f.id = e.getId();
		f.nom = e.getNom();
		f.secteur = e.getSecteur();
		f.adresse = e.getAdresse();
		f.ville = e.getVille();
		f.email = e.getEmail();
		f.telephone = e.getTelephone();
		f.siteWeb = e.getSiteWeb();
		return f;
	}

	public Entreprise toEntity() {
		Entreprise e = new Entreprise(nom, secteur, adresse, ville, email, telephone);
		e.setSiteWeb(siteWeb);
		return e;
	}

}
