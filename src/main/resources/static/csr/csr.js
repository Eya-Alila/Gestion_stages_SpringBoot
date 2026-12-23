/*
 * Interface CSR (Client-Side Rendering) : application monopage en JavaScript pur.
 * Toutes les données viennent de l'API REST (/api/**) avec un jeton JWT ; le navigateur
 * construit les pages (aucun rendu serveur, contrairement à l'interface SSR Thymeleaf).
 */
(() => {
	'use strict';

	const API = '/api';
	const NOMBRES = ['etudiantId', 'entrepriseId', 'etapeId', 'enseignantId', 'avancement'];
	const BOOLEENS = ['soumettre', 'accepte'];

	// ------------------------------------------------------------------ utilitaires

	const $ = (sel, el = document) => el.querySelector(sel);
	const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
	const dateFr = (d) => (d ? new Date(d).toLocaleDateString('fr-FR') : '-');
	const dateHeureFr = (d) => (d ? new Date(d).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' }) : '-');

	const session = {
		get token() { return sessionStorage.getItem('csr.token'); },
		get user() { try { return JSON.parse(sessionStorage.getItem('csr.user')); } catch (e) { return null; } },
		save(token, user) { sessionStorage.setItem('csr.token', token); sessionStorage.setItem('csr.user', JSON.stringify(user)); },
		clear() { sessionStorage.removeItem('csr.token'); sessionStorage.removeItem('csr.user'); }
	};

	class ApiError extends Error {
		constructor(status, probleme) {
			super((probleme && (probleme.detail || probleme.title)) || ('Erreur HTTP ' + status));
			this.status = status;
			this.probleme = probleme;
		}
		get details() {
			const e = this.probleme && this.probleme.erreurs;
			return e ? Object.entries(e).map(([champ, msg]) => champ + ' : ' + msg).join(' ; ') : '';
		}
	}

	async function api(methode, chemin, corps) {
		const headers = { Accept: 'application/json' };
		if (corps !== undefined) headers['Content-Type'] = 'application/json';
		if (session.token) headers.Authorization = 'Bearer ' + session.token;
		const res = await fetch(API + chemin, { method: methode, headers, body: corps === undefined ? undefined : JSON.stringify(corps) });
		if (res.status === 401 && chemin !== '/auth/login') {
			deconnecter();
			throw new ApiError(401, { detail: 'Session expirée : veuillez vous reconnecter.' });
		}
		if (res.status === 204) return null;
		const texte = await res.text();
		let data = null;
		try { data = texte ? JSON.parse(texte) : null; } catch (e) { /* corps non JSON */ }
		if (!res.ok) throw new ApiError(res.status, data);
		return data;
	}

	function flash(message, type = 'success') {
		const div = document.createElement('div');
		div.className = 'alert alert-' + type + ' alert-dismissible';
		div.innerHTML = esc(message) + '<button type="button" class="btn-close" data-action="fermer-alerte"></button>';
		$('#flash').appendChild(div);
		setTimeout(() => div.remove(), 6000);
	}

	function erreur(e) {
		console.error(e);
		flash(e.message + (e.details ? ' (' + e.details + ')' : ''), 'danger');
	}

	/** Lit un formulaire : chaînes vides -> null, champs numériques et booléens convertis. */
	function lireFormulaire(form) {
		const data = {};
		new FormData(form).forEach((v, k) => { data[k] = typeof v === 'string' && v.trim() === '' ? null : v; });
		NOMBRES.forEach((k) => { if (data[k] != null) data[k] = Number(data[k]); });
		BOOLEENS.forEach((k) => { if (form.elements[k]) data[k] = form.elements[k].checked; });
		return data;
	}

	const options = (liste, valeur, libelle, choisi, vide) =>
		(vide ? '<option value="">' + esc(vide) + '</option>' : '') +
		liste.map((o) => '<option value="' + esc(o[valeur]) + '"' + (String(o[valeur]) === String(choisi) ? ' selected' : '') + '>' + esc(typeof libelle === 'function' ? libelle(o) : o[libelle]) + '</option>').join('');

	const badgeStatut = (s, libelle) => {
		const couleurs = { PLANIFIE: 'secondary', EN_COURS: 'primary', TERMINE: 'success', ANNULE: 'dark', A_FAIRE: 'secondary', SOUMISE: 'warning', VALIDEE: 'success', REFUSEE: 'danger', PLANIFIEE: 'info', TENUE: 'success', ANNULEE: 'dark' };
		return '<span class="badge text-bg-' + (couleurs[s] || 'secondary') + '">' + esc(libelle || s) + '</span>';
	};
	const barre = (p) => '<div class="progress"><div class="progress-bar" style="width:' + p + '%">' + p + ' %</div></div>';

	// ------------------------------------------------------------------ authentification / navigation

	function vueLogin() {
		$('#navbar').classList.add('d-none');
		$('#content').innerHTML = `
			<div class="card login-box shadow-sm"><div class="card-body">
				<h4 class="card-title mb-3">Connexion</h4>
				<form data-form="login">
					<div class="mb-3"><label class="form-label">Email</label><input class="form-control" type="email" name="email" required autofocus></div>
					<div class="mb-3"><label class="form-label">Mot de passe</label><input class="form-control" type="password" name="motDePasse" required></div>
					<button class="btn btn-primary w-100">Se connecter</button>
				</form>
				<p class="text-muted small mt-3 mb-0">Comptes de démonstration : admin@iit.tn / admin123 ·
				sami.bensalah@iit.tn / ens123 · yassine.gharbi@iit.tn / etu123</p>
			</div></div>`;
	}

	async function connecter(form) {
		const data = lireFormulaire(form);
		const rep = await api('POST', '/auth/login', { email: data.email, motDePasse: data.motDePasse });
		session.save(rep.token, { email: rep.email, nomComplet: rep.nomComplet, role: rep.role });
		location.hash = '#/';
		await afficher();
	}

	function deconnecter() {
		session.clear();
		location.hash = '';
		vueLogin();
	}

	const MENUS = {
		ADMIN: [['tableau', 'Tableau de bord'], ['etudiants', 'Étudiants'], ['enseignants', 'Enseignants'], ['entreprises', 'Entreprises'], ['stages', 'Stages']],
		ENSEIGNANT: [['accueil', 'Accueil'], ['etudiants', 'Mes étudiants'], ['stages', 'Stages encadrés']],
		ETUDIANT: [['stage', 'Mon stage']]
	};

	async function afficher() {
		const user = session.user;
		if (!user || !session.token) { vueLogin(); return; }
		const [route, id] = (location.hash.replace(/^#\/?/, '') || '').split('/');
		const menu = MENUS[user.role] || [];
		const courante = route || menu[0][0];
		$('#navbar').classList.remove('d-none');
		$('#userinfo').textContent = user.nomComplet + ' (' + user.role.toLowerCase() + ')';
		$('#menu').innerHTML = menu.map(([cle, lib]) => '<a class="nav-link' + (cle === courante ? ' active' : '') + '" href="#/' + cle + '">' + esc(lib) + '</a>').join('');
		const vue = (VUES[user.role] || {})[courante];
		try {
			$('#content').innerHTML = vue ? await vue(id) : '<div class="alert alert-warning">Page introuvable.</div>';
		} catch (e) {
			$('#content').innerHTML = '<div class="alert alert-danger">' + esc(e.message) + '</div>';
		}
	}

	// ------------------------------------------------------------------ vues ADMINISTRATEUR

	async function vueTableau() {
		const s = await api('GET', '/admin/statistiques');
		const carte = (titre, valeur, style = 'primary') => '<div class="col-6 col-md-3"><div class="card stat-card text-bg-' + style + ' h-100"><div class="card-body"><div class="small">' + titre + '</div><div class="display-6">' + valeur + '</div></div></div></div>';
		const statuts = Object.entries(s.stagesParStatut).map(([k, v]) => '<li class="list-group-item d-flex justify-content-between">' + badgeStatut(k, k.replace('_', ' ').toLowerCase()) + '<strong>' + v + '</strong></li>').join('');
		const parEnt = s.stagesParEntreprise.map((e) => '<tr><td>' + esc(e.entreprise) + '</td><td class="text-end">' + e.nombre + '</td></tr>').join('') || '<tr><td colspan="2" class="text-muted">Aucun stage</td></tr>';
		return `<h3 class="mb-3">Tableau de bord</h3>
			<div class="row g-3 mb-4">
				${carte('Étudiants', s.totalEtudiants)}${carte('Enseignants', s.totalEnseignants, 'info')}
				${carte('Entreprises', s.totalEntreprises, 'secondary')}${carte('Stages', s.totalStages, 'success')}
				${carte('Étudiants sans encadrant', s.etudiantsSansEncadrant, s.etudiantsSansEncadrant ? 'danger' : 'success')}
				${carte('Étapes à valider', s.etapesAValider, 'warning')}
				${carte('Réunions planifiées', s.reunionsPlanifiees, 'info')}
				${carte('Avancement moyen (en cours)', s.avancementMoyen + ' %', 'primary')}
			</div>
			<div class="row g-3">
				<div class="col-md-5"><div class="card"><div class="card-header">Stages par statut</div><ul class="list-group list-group-flush">${statuts}</ul></div></div>
				<div class="col-md-7"><div class="card"><div class="card-header">Stages par entreprise</div><table class="table mb-0"><tbody>${parEnt}</tbody></table></div></div>
			</div>`;
	}

	/** Vue CRUD générique (liste + formulaire) pilotée par une configuration. */
	const crudEtat = { edition: null };
	function crud(cfg, lignes, ctx) {
		const edition = crudEtat.edition;
		const ligne = edition && edition !== 'new' ? lignes.find((l) => l.id === edition) : null;
		const champs = cfg.champs(ctx).filter((c) => !(c.creationSeulement && ligne));
		const formulaire = !edition ? '' : `
			<div class="card mb-3"><div class="card-body">
				<h5>${ligne ? 'Modifier' : 'Ajouter'} : ${esc(cfg.singulier)}</h5>
				<form data-form="crud" data-endpoint="${cfg.endpoint}" data-id="${ligne ? ligne.id : ''}">
					<div class="row g-3">${champs.map((c) => {
						const val = ligne ? ligne[c.nom] : (c.defaut ?? '');
						const requis = c.requis && !(c.requisCreationSeulement && ligne) ? ' required' : '';
						let saisie;
						if (c.type === 'select') saisie = '<select class="form-select" name="' + c.nom + '"' + requis + '>' + c.options(ligne) + '</select>';
						else if (c.type === 'textarea') saisie = '<textarea class="form-control" name="' + c.nom + '" rows="2">' + esc(val) + '</textarea>';
						else saisie = '<input class="form-control" type="' + (c.type || 'text') + '" name="' + c.nom + '" value="' + (c.type === 'password' ? '' : esc(val)) + '"' + requis + (c.aide && ligne ? ' placeholder="' + esc(c.aide) + '"' : '') + '>';
						return '<div class="col-md-' + (c.largeur || 4) + '"><label class="form-label">' + esc(c.libelle) + (requis ? ' *' : '') + '</label>' + saisie + '</div>';
					}).join('')}</div>
					<div class="mt-3"><button class="btn btn-primary">Enregistrer</button>
					<button type="button" class="btn btn-outline-secondary" data-action="crud-annuler">Annuler</button></div>
				</form></div></div>`;
		const entete = '<tr>' + cfg.colonnes.map((c) => '<th>' + esc(c.libelle) + '</th>').join('') + '<th></th></tr>';
		const corps = lignes.map((l) => '<tr>' + cfg.colonnes.map((c) => '<td>' + c.rendu(l, ctx) + '</td>').join('') +
			'<td class="table-actions text-end">' + (cfg.actions ? cfg.actions(l) : '') +
			'<button class="btn btn-sm btn-outline-primary me-1" data-action="crud-modifier" data-id="' + l.id + '">Modifier</button>' +
			'<button class="btn btn-sm btn-outline-danger" data-action="crud-supprimer" data-id="' + l.id + '" data-endpoint="' + cfg.endpoint + '">Supprimer</button></td></tr>').join('');
		return `<div class="card-title-bar mb-3"><h3 class="mb-0">${esc(cfg.titre)}</h3>
			<button class="btn btn-primary" data-action="crud-ajouter">+ Ajouter</button></div>
			${formulaire}<div class="card"><div class="table-responsive"><table class="table table-hover align-middle mb-0"><thead>${entete}</thead><tbody>${corps || '<tr><td colspan="9" class="text-muted p-3">Aucun enregistrement</td></tr>'}</tbody></table></div></div>`;
	}

	const CFG = {
		etudiants: {
			titre: 'Étudiants', singulier: 'étudiant', endpoint: '/admin/etudiants',
			champs: () => [
				{ nom: 'nom', libelle: 'Nom', requis: true }, { nom: 'prenom', libelle: 'Prénom', requis: true },
				{ nom: 'email', libelle: 'Email', type: 'email', requis: true },
				{ nom: 'motDePasse', libelle: 'Mot de passe', type: 'password', requis: true, requisCreationSeulement: true, aide: 'Laisser vide pour ne pas changer' },
				{ nom: 'numeroEtudiant', libelle: 'N° étudiant', requis: true },
				{ nom: 'filiere', libelle: 'Filière' }, { nom: 'niveau', libelle: 'Niveau' }
			],
			colonnes: [
				{ libelle: 'Nom', rendu: (e) => esc(e.prenom + ' ' + e.nom) }, { libelle: 'Email', rendu: (e) => esc(e.email) },
				{ libelle: 'N°', rendu: (e) => esc(e.numeroEtudiant) }, { libelle: 'Filière', rendu: (e) => esc(e.filiere) },
				{ libelle: 'Encadrant', rendu: (e, ctx) => '<select class="form-select form-select-sm" data-change="affecter" data-id="' + e.id + '">' + options(ctx.enseignants, 'id', (x) => x.prenom + ' ' + x.nom, e.encadrantId, '— non affecté —') + '</select>' }
			]
		},
		enseignants: {
			titre: 'Enseignants', singulier: 'enseignant', endpoint: '/admin/enseignants',
			champs: () => [
				{ nom: 'nom', libelle: 'Nom', requis: true }, { nom: 'prenom', libelle: 'Prénom', requis: true },
				{ nom: 'email', libelle: 'Email', type: 'email', requis: true },
				{ nom: 'motDePasse', libelle: 'Mot de passe', type: 'password', requis: true, requisCreationSeulement: true, aide: 'Laisser vide pour ne pas changer' },
				{ nom: 'departement', libelle: 'Département' }, { nom: 'specialite', libelle: 'Spécialité' }
			],
			colonnes: [
				{ libelle: 'Nom', rendu: (e) => esc(e.prenom + ' ' + e.nom) }, { libelle: 'Email', rendu: (e) => esc(e.email) },
				{ libelle: 'Département', rendu: (e) => esc(e.departement) }, { libelle: 'Spécialité', rendu: (e) => esc(e.specialite) },
				{ libelle: 'Étudiants', rendu: (e) => e.nombreEtudiants }
			]
		},
		entreprises: {
			titre: 'Entreprises d\'accueil', singulier: 'entreprise', endpoint: '/admin/entreprises',
			champs: () => [
				{ nom: 'nom', libelle: 'Nom', requis: true }, { nom: 'secteur', libelle: 'Secteur' }, { nom: 'ville', libelle: 'Ville' },
				{ nom: 'adresse', libelle: 'Adresse' }, { nom: 'email', libelle: 'Email', type: 'email' }, { nom: 'telephone', libelle: 'Téléphone' },
				{ nom: 'siteWeb', libelle: 'Site web' }
			],
			colonnes: [
				{ libelle: 'Nom', rendu: (e) => esc(e.nom) }, { libelle: 'Secteur', rendu: (e) => esc(e.secteur) },
				{ libelle: 'Ville', rendu: (e) => esc(e.ville) }, { libelle: 'Contact', rendu: (e) => esc(e.email) + '<br><small class="text-muted">' + esc(e.telephone) + '</small>' }
			]
		},
		stages: {
			titre: 'Stages', singulier: 'stage', endpoint: '/admin/stages',
			champs: (ctx) => [
				{ nom: 'etudiantId', libelle: 'Étudiant', type: 'select', requis: true, creationSeulement: true, options: () => options(ctx.etudiants, 'id', (e) => e.prenom + ' ' + e.nom, '', '— choisir —') },
				{ nom: 'entrepriseId', libelle: 'Entreprise', type: 'select', requis: true, options: (l) => options(ctx.entreprises, 'id', 'nom', l && l.entrepriseId, '— choisir —') },
				{ nom: 'statut', libelle: 'Statut', type: 'select', options: (l) => options([{ v: 'PLANIFIE', l: 'Planifié' }, { v: 'EN_COURS', l: 'En cours' }, { v: 'TERMINE', l: 'Terminé' }, { v: 'ANNULE', l: 'Annulé' }], 'v', 'l', l ? l.statut : 'PLANIFIE') },
				{ nom: 'sujet', libelle: 'Sujet', requis: true, largeur: 6 },
				{ nom: 'dateDebut', libelle: 'Début', type: 'date', requis: true, largeur: 3 }, { nom: 'dateFin', libelle: 'Fin', type: 'date', requis: true, largeur: 3 },
				{ nom: 'tuteurNom', libelle: 'Tuteur entreprise' }, { nom: 'tuteurEmail', libelle: 'Email du tuteur', type: 'email' },
				{ nom: 'description', libelle: 'Description', type: 'textarea', largeur: 12 }
			],
			colonnes: [
				{ libelle: 'Sujet', rendu: (s) => esc(s.sujet) }, { libelle: 'Étudiant', rendu: (s) => esc(s.etudiantNom) },
				{ libelle: 'Entreprise', rendu: (s) => esc(s.entrepriseNom) }, { libelle: 'Encadrant', rendu: (s) => esc(s.encadrantNom || '—') },
				{ libelle: 'Période', rendu: (s) => dateFr(s.dateDebut) + ' → ' + dateFr(s.dateFin) },
				{ libelle: 'Statut', rendu: (s) => badgeStatut(s.statut, s.statutLibelle) }, { libelle: 'Avancement', rendu: (s) => barre(s.avancementGlobal) }
			],
			actions: (s) => '<a class="btn btn-sm btn-outline-secondary me-1" href="#/stage-suivi/' + s.id + '">Suivi</a>'
		}
	};

	async function vueCrud(cle) {
		const cfg = CFG[cle];
		const ctx = {};
		const [lignes] = await Promise.all([
			api('GET', cfg.endpoint),
			cle === 'etudiants' ? api('GET', '/admin/enseignants').then((r) => { ctx.enseignants = r; }) : null,
			cle === 'stages' ? Promise.all([api('GET', '/admin/etudiants'), api('GET', '/admin/entreprises')]).then(([e, n]) => { ctx.etudiants = e; ctx.entreprises = n; }) : null
		]);
		return crud(cfg, lignes, ctx);
	}

	// ------------------------------------------------------------------ vues ENSEIGNANT

	async function vueEnseignantAccueil() {
		const [aValider, reunions] = await Promise.all([api('GET', '/enseignant/etapes/a-valider'), api('GET', '/enseignant/reunions/prochaines')]);
		const lignesEtapes = aValider.map((e) => '<tr><td>' + esc(e.titre) + '</td><td>' + esc(e.commentaireEtudiant || '') + '</td><td class="text-end"><a class="btn btn-sm btn-outline-primary" href="#/stage-suivi/' + e.stageId + '">Examiner</a></td></tr>').join('');
		const lignesReunions = reunions.map((r) => '<tr><td>' + dateHeureFr(r.dateHeure) + '</td><td>' + esc(r.lieu) + '</td><td>' + esc(r.ordreDuJour) + '</td><td class="text-end"><a class="btn btn-sm btn-outline-secondary" href="#/stage-suivi/' + r.stageId + '">Stage</a></td></tr>').join('');
		return `<h3 class="mb-3">Accueil de l'enseignant</h3><div class="row g-3">
			<div class="col-lg-6"><div class="card"><div class="card-header">Étapes en attente de validation (${aValider.length})</div><table class="table mb-0"><tbody>${lignesEtapes || '<tr><td class="text-muted">Rien à valider</td></tr>'}</tbody></table></div></div>
			<div class="col-lg-6"><div class="card"><div class="card-header">Prochaines réunions (${reunions.length})</div><table class="table mb-0"><tbody>${lignesReunions || '<tr><td class="text-muted">Aucune réunion planifiée</td></tr>'}</tbody></table></div></div></div>`;
	}

	async function vueEnseignantEtudiants() {
		const liste = await api('GET', '/enseignant/etudiants');
		const lignes = liste.map((e) => '<tr><td>' + esc(e.prenom + ' ' + e.nom) + '</td><td>' + esc(e.email) + '</td><td>' + esc(e.numeroEtudiant) + '</td><td>' + esc(e.filiere) + ' ' + esc(e.niveau) + '</td></tr>').join('');
		return '<h3 class="mb-3">Mes étudiants</h3><div class="card"><table class="table mb-0"><thead><tr><th>Nom</th><th>Email</th><th>N°</th><th>Filière</th></tr></thead><tbody>' + (lignes || '<tr><td class="text-muted" colspan="4">Aucun étudiant affecté</td></tr>') + '</tbody></table></div>';
	}

	async function vueListeStages(base) {
		const stages = await api('GET', base);
		const lignes = stages.map((s) => '<tr><td>' + esc(s.sujet) + '</td><td>' + esc(s.etudiantNom) + '</td><td>' + esc(s.entrepriseNom) + '</td><td>' + badgeStatut(s.statut, s.statutLibelle) + '</td><td style="min-width:140px">' + barre(s.avancementGlobal) + '</td><td class="text-end"><a class="btn btn-sm btn-outline-primary" href="#/stage-suivi/' + s.id + '">Suivi</a></td></tr>').join('');
		return '<h3 class="mb-3">Stages encadrés</h3><div class="card"><table class="table align-middle mb-0"><thead><tr><th>Sujet</th><th>Étudiant</th><th>Entreprise</th><th>Statut</th><th>Avancement</th><th></th></tr></thead><tbody>' + (lignes || '<tr><td colspan="6" class="text-muted">Aucun stage</td></tr>') + '</tbody></table></div>';
	}

	// ------------------------------------------------------------------ suivi d'un stage (3 rôles)

	async function vueSuivi(id) {
		const role = session.user.role;
		const chemin = role === 'ADMIN' ? '/admin/stages/' + id + '/suivi' : role === 'ENSEIGNANT' ? '/enseignant/stages/' + id + '/suivi' : '/etudiant/stage';
		const suivi = await api('GET', chemin);
		const s = suivi.stage;
		const ens = role === 'ENSEIGNANT';
		const etu = role === 'ETUDIANT';
		const stageActif = s.statut === 'PLANIFIE' || s.statut === 'EN_COURS';

		const etapes = suivi.etapes.map((e) => {
			let actions = '';
			if (etu && stageActif && e.statut !== 'VALIDEE' && e.statut !== 'SOUMISE') {
				actions = `<form class="row g-1 align-items-center" data-form="avancement" data-id="${e.id}">
					<div class="col-auto"><input class="form-control form-control-sm" style="width:70px" type="number" min="0" max="100" name="avancement" value="${e.avancement}" title="Avancement (%)"></div>
					<div class="col"><input class="form-control form-control-sm" name="commentaire" placeholder="Commentaire" value="${esc(e.commentaireEtudiant || '')}"></div>
					<div class="col-auto form-check"><input class="form-check-input" type="checkbox" name="soumettre" id="sm${e.id}"><label class="form-check-label small" for="sm${e.id}">Soumettre</label></div>
					<div class="col-auto"><button class="btn btn-sm btn-primary">Déclarer</button></div></form>`;
			}
			if (ens && e.statut === 'SOUMISE') {
				actions = '<button class="btn btn-sm btn-success me-1" data-action="valider-etape" data-id="' + e.id + '" data-accepte="true">Valider</button>' +
					'<button class="btn btn-sm btn-outline-danger" data-action="valider-etape" data-id="' + e.id + '" data-accepte="false">Refuser</button>';
			}
			if (ens) actions += ' <button class="btn btn-sm btn-link text-danger" data-action="supprimer-etape" data-id="' + e.id + '">Supprimer</button>';
			return '<tr><td><strong>' + esc(e.titre) + '</strong><br><small class="text-muted">' + esc(e.description || '') + '</small></td><td>' + dateFr(e.dateEcheance) + '</td><td>' + badgeStatut(e.statut, e.statutLibelle) + '</td><td style="min-width:120px">' + barre(e.avancement) + '</td><td><small>' + esc(e.commentaireEtudiant || '') + (e.commentaireEnseignant ? '<br><em class="text-primary">Encadrant : ' + esc(e.commentaireEnseignant) + '</em>' : '') + '</small></td><td>' + actions + '</td></tr>';
		}).join('');

		const livrables = suivi.livrables.map((l) => '<li class="list-group-item d-flex justify-content-between"><div><strong>' + esc(l.titre) + '</strong>' + (l.etapeTitre ? ' <span class="badge text-bg-light">' + esc(l.etapeTitre) + '</span>' : '') + '<br><small>' + esc(l.description || '') + '</small>' + (l.lien ? '<br><a href="' + esc(l.lien) + '" target="_blank" rel="noopener noreferrer">' + esc(l.lien) + '</a>' : '') + '<br><small class="text-muted">Déposé le ' + dateHeureFr(l.dateDepot) + '</small></div>' + (etu ? '<button class="btn btn-sm btn-link text-danger" data-action="supprimer-livrable" data-id="' + l.id + '">Supprimer</button>' : '') + '</li>').join('');

		const reunions = suivi.reunions.map((r) => '<li class="list-group-item d-flex justify-content-between"><div>' + badgeStatut(r.statut, r.statutLibelle) + ' <strong>' + dateHeureFr(r.dateHeure) + '</strong> — ' + esc(r.lieu || '') + '<br><small>' + esc(r.ordreDuJour || '') + '</small>' + (r.compteRendu ? '<br><small class="text-success">CR : ' + esc(r.compteRendu) + '</small>' : '') + '</div>' + (ens ? '<div class="text-nowrap"><button class="btn btn-sm btn-link" data-action="cr-reunion" data-id="' + r.id + '" data-date="' + esc(r.dateHeure) + '" data-lieu="' + esc(r.lieu || '') + '" data-odj="' + esc(r.ordreDuJour || '') + '">Clôturer</button><button class="btn btn-sm btn-link text-danger" data-action="supprimer-reunion" data-id="' + r.id + '">Supprimer</button></div>' : '') + '</li>').join('');

		const observations = suivi.observations.map((o) => '<li class="list-group-item d-flex justify-content-between"><div><span class="badge text-bg-' + (o.type === 'RECOMMANDATION' ? 'warning' : 'info') + '">' + esc(o.typeLibelle) + '</span> ' + esc(o.contenu) + '<br><small class="text-muted">' + esc(o.auteurNom) + ' — ' + dateHeureFr(o.dateCreation) + '</small></div>' + (ens ? '<button class="btn btn-sm btn-link text-danger" data-action="supprimer-observation" data-id="' + o.id + '">Supprimer</button>' : '') + '</li>').join('');

		const formEtape = !ens ? '' : `<form class="row g-2 p-3 border-top" data-form="etape" data-stage="${s.id}"><div class="col-md-4"><input class="form-control form-control-sm" name="titre" placeholder="Titre de l'étape *" required></div><div class="col-md-4"><input class="form-control form-control-sm" name="description" placeholder="Description"></div><div class="col-md-2"><input class="form-control form-control-sm" type="date" name="dateEcheance"></div><div class="col-md-2"><button class="btn btn-sm btn-primary w-100">Ajouter l'étape</button></div></form>`;
		const formLivrable = !(etu && stageActif) ? '' : `<form class="p-3 border-top" data-form="livrable" data-stage="${s.id}"><div class="row g-2"><div class="col-6"><input class="form-control form-control-sm" name="titre" placeholder="Titre *" required></div><div class="col-6"><select class="form-select form-select-sm" name="etapeId"><option value="">Étape (facultatif)</option>${options(suivi.etapes, 'id', 'titre')}</select></div><div class="col-12"><input class="form-control form-control-sm" name="lien" placeholder="Lien (dépôt Git, drive...)"></div><div class="col-12"><input class="form-control form-control-sm" name="description" placeholder="Description"></div><div class="col-12"><button class="btn btn-sm btn-primary">Déposer</button></div></div></form>`;
		const formReunion = !ens ? '' : `<form class="p-3 border-top" data-form="reunion" data-stage="${s.id}"><div class="row g-2"><div class="col-6"><input class="form-control form-control-sm" type="datetime-local" name="dateHeure" required></div><div class="col-6"><input class="form-control form-control-sm" name="lieu" placeholder="Lieu ou lien visio"></div><div class="col-12"><input class="form-control form-control-sm" name="ordreDuJour" placeholder="Ordre du jour"></div><div class="col-12"><button class="btn btn-sm btn-primary">Planifier une réunion</button></div></div></form>`;
		const formObservation = !ens ? '' : `<form class="p-3 border-top" data-form="observation" data-stage="${s.id}"><div class="row g-2"><div class="col-4"><select class="form-select form-select-sm" name="type"><option value="OBSERVATION">Observation</option><option value="RECOMMANDATION">Recommandation</option></select></div><div class="col-8"><input class="form-control form-control-sm" name="contenu" placeholder="Contenu *" required></div><div class="col-12"><button class="btn btn-sm btn-primary">Ajouter</button></div></div></form>`;

		const retour = etu ? '' : '<a href="#/stages" class="btn btn-sm btn-outline-secondary mb-3">← Retour aux stages</a>';
		return `${retour}
			<div class="card mb-3"><div class="card-body">
				<div class="card-title-bar"><h4 class="mb-1">${esc(s.sujet)}</h4>${badgeStatut(s.statut, s.statutLibelle)}</div>
				<p class="text-muted mb-2">${esc(s.description || '')}</p>
				<div class="row small"><div class="col-md-4"><strong>Étudiant :</strong> ${esc(s.etudiantNom)}</div><div class="col-md-4"><strong>Entreprise :</strong> ${esc(s.entrepriseNom)}</div><div class="col-md-4"><strong>Encadrant :</strong> ${esc(s.encadrantNom || '—')}</div>
				<div class="col-md-4"><strong>Période :</strong> ${dateFr(s.dateDebut)} → ${dateFr(s.dateFin)}</div><div class="col-md-4"><strong>Tuteur :</strong> ${esc(s.tuteurNom || '—')} ${esc(s.tuteurEmail || '')}</div></div>
				<div class="mt-3">${barre(s.avancementGlobal)}</div></div></div>
			<div class="card mb-3"><div class="card-header">Étapes de progression</div><div class="table-responsive"><table class="table align-middle mb-0"><thead><tr><th>Étape</th><th>Échéance</th><th>Statut</th><th>Avancement</th><th>Commentaires</th><th></th></tr></thead><tbody>${etapes || '<tr><td colspan="6" class="text-muted">Aucune étape définie</td></tr>'}</tbody></table></div>${formEtape}</div>
			<div class="row g-3">
				<div class="col-lg-6"><div class="card h-100"><div class="card-header">Livrables</div><ul class="list-group list-group-flush">${livrables || '<li class="list-group-item text-muted">Aucun livrable</li>'}</ul>${formLivrable}</div></div>
				<div class="col-lg-6"><div class="card h-100"><div class="card-header">Réunions de suivi</div><ul class="list-group list-group-flush">${reunions || '<li class="list-group-item text-muted">Aucune réunion</li>'}</ul>${formReunion}</div></div>
				<div class="col-12"><div class="card"><div class="card-header">Observations et recommandations</div><ul class="list-group list-group-flush">${observations || '<li class="list-group-item text-muted">Aucune observation</li>'}</ul>${formObservation}</div></div>
			</div>`;
	}

	const VUES = {
		ADMIN: { tableau: vueTableau, etudiants: () => vueCrud('etudiants'), enseignants: () => vueCrud('enseignants'), entreprises: () => vueCrud('entreprises'), stages: () => vueCrud('stages'), 'stage-suivi': vueSuivi },
		ENSEIGNANT: { accueil: vueEnseignantAccueil, etudiants: vueEnseignantEtudiants, stages: () => vueListeStages('/enseignant/stages'), 'stage-suivi': vueSuivi },
		ETUDIANT: { stage: vueSuivi }
	};

	// ------------------------------------------------------------------ gestionnaires d'événements

	const FORMULAIRES = {
		login: connecter,
		crud: async (form) => {
			const id = form.dataset.id;
			await api(id ? 'PUT' : 'POST', form.dataset.endpoint + (id ? '/' + id : ''), lireFormulaire(form));
			crudEtat.edition = null;
			flash(id ? 'Modification enregistrée.' : 'Enregistrement créé.');
			await afficher();
		},
		avancement: async (form) => {
			await api('PUT', '/etudiant/etapes/' + form.dataset.id + '/avancement', lireFormulaire(form));
			flash('Avancement déclaré.'); await afficher();
		},
		livrable: async (form) => {
			await api('POST', '/etudiant/stages/' + form.dataset.stage + '/livrables', lireFormulaire(form));
			flash('Livrable déposé.'); await afficher();
		},
		etape: async (form) => {
			await api('POST', '/enseignant/stages/' + form.dataset.stage + '/etapes', lireFormulaire(form));
			flash('Étape ajoutée.'); await afficher();
		},
		reunion: async (form) => {
			await api('POST', '/enseignant/stages/' + form.dataset.stage + '/reunions', lireFormulaire(form));
			flash('Réunion planifiée.'); await afficher();
		},
		observation: async (form) => {
			await api('POST', '/enseignant/stages/' + form.dataset.stage + '/observations', lireFormulaire(form));
			flash('Observation ajoutée.'); await afficher();
		}
	};

	const ACTIONS = {
		logout: () => deconnecter(),
		'fermer-alerte': (el) => el.closest('.alert').remove(),
		'crud-ajouter': () => { crudEtat.edition = 'new'; return afficher(); },
		'crud-modifier': (el) => { crudEtat.edition = Number(el.dataset.id); return afficher(); },
		'crud-annuler': () => { crudEtat.edition = null; return afficher(); },
		'crud-supprimer': async (el) => {
			if (!confirm('Confirmer la suppression ?')) return;
			await api('DELETE', el.dataset.endpoint + '/' + el.dataset.id);
			flash('Suppression effectuée.'); await afficher();
		},
		'valider-etape': async (el) => {
			const accepte = el.dataset.accepte === 'true';
			const commentaire = prompt(accepte ? 'Commentaire de validation (facultatif) :' : 'Motif du refus :');
			if (commentaire === null) return;
			await api('PUT', '/enseignant/etapes/' + el.dataset.id + '/validation', { accepte, commentaire: commentaire || null });
			flash(accepte ? 'Étape validée.' : 'Étape refusée.'); await afficher();
		},
		'supprimer-etape': async (el) => { if (confirm('Supprimer cette étape ?')) { await api('DELETE', '/enseignant/etapes/' + el.dataset.id); await afficher(); } },
		'supprimer-livrable': async (el) => { if (confirm('Supprimer ce livrable ?')) { await api('DELETE', '/etudiant/livrables/' + el.dataset.id); await afficher(); } },
		'supprimer-reunion': async (el) => { if (confirm('Supprimer cette réunion ?')) { await api('DELETE', '/enseignant/reunions/' + el.dataset.id); await afficher(); } },
		'supprimer-observation': async (el) => { if (confirm('Supprimer cette observation ?')) { await api('DELETE', '/enseignant/observations/' + el.dataset.id); await afficher(); } },
		'cr-reunion': async (el) => {
			const compteRendu = prompt('Compte rendu de la réunion :');
			if (compteRendu === null) return;
			await api('PUT', '/enseignant/reunions/' + el.dataset.id, { dateHeure: el.dataset.date, lieu: el.dataset.lieu || null, ordreDuJour: el.dataset.odj || null, compteRendu, statut: 'TENUE' });
			flash('Réunion clôturée.'); await afficher();
		}
	};

	document.addEventListener('submit', async (e) => {
		const form = e.target.closest('form[data-form]');
		if (!form) return;
		e.preventDefault();
		try { await FORMULAIRES[form.dataset.form](form); } catch (err) { erreur(err); }
	});

	document.addEventListener('click', async (e) => {
		const el = e.target.closest('[data-action]');
		if (!el || !ACTIONS[el.dataset.action]) return;
		try { await ACTIONS[el.dataset.action](el); } catch (err) { erreur(err); }
	});

	document.addEventListener('change', async (e) => {
		const el = e.target.closest('[data-change="affecter"]');
		if (!el) return;
		try {
			await api('PUT', '/admin/etudiants/' + el.dataset.id + '/encadrant', { enseignantId: el.value ? Number(el.value) : null });
			flash('Affectation enregistrée.');
		} catch (err) { erreur(err); await afficher(); }
	});

	window.addEventListener('hashchange', () => { crudEtat.edition = null; afficher(); });
	afficher();
})();
