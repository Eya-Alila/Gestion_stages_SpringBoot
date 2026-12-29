/*
 * Interface CSR (Client-Side Rendering) : application monopage en JavaScript pur.
 * Toutes les données viennent de l'API REST (/api/**) avec un jeton JWT ; le navigateur
 * construit les pages (aucun rendu serveur, contrairement à l'interface SSR Thymeleaf).
 * Le design (menu latéral, cartes, boutons Retour...) est volontairement identique à l'interface SSR.
 */
(() => {
	'use strict';

	// API REST du back (Spring Boot, port 8080) : autre origine que cette page (port 3000), autorisée par CORS
	const API = location.protocol + '//' + location.hostname + ':8080/api';
	const NOMBRES = ['etudiantId', 'entrepriseId', 'etapeId', 'enseignantId', 'avancement'];

	// ------------------------------------------------------------------ utilitaires

	const $ = (sel, el = document) => el.querySelector(sel);
	const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
	const dateFr = (d) => (d ? new Date(d).toLocaleDateString('fr-FR') : '—');
	const dateHeureFr = (d) => (d ? new Date(d).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' }) : '—');
	const nomComplet = (x) => x.prenom + ' ' + x.nom;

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
		get champs() { return (this.probleme && this.probleme.erreurs) || null; }
	}

	async function api(methode, chemin, corps) {
		const headers = { Accept: 'application/json' };
		if (corps !== undefined) headers['Content-Type'] = 'application/json';
		if (session.token) headers.Authorization = 'Bearer ' + session.token;
		let res;
		try {
			res = await fetch(API + chemin, { method: methode, headers, body: corps === undefined ? undefined : JSON.stringify(corps) });
		} catch (e) {
			throw new ApiError(0, { detail: 'Le serveur (API REST) est injoignable.' });
		}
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

	// ------------------------------------------------------------------ éléments d'interface communs (équivalents des fragments Thymeleaf)

	const ic = (nom) => '<i class="bi bi-' + nom + '"></i>';
	const retour = (href, libelle) => '<a class="btn-back" href="' + href + '">' + ic('arrow-left') + '<span>' + esc(libelle) + '</span></a>';
	const vide = (icone, texte) => '<div class="empty">' + ic(icone) + '<span>' + esc(texte) + '</span></div>';
	const stat = (icone, ton, valeur, libelle) => '<div class="col-6 col-lg-3"><div class="stat"><span class="icon tone-' + ton + '">' + ic(icone) + '</span><div><div class="value">' + esc(valeur) + '</div><div class="label">' + esc(libelle) + '</div></div></div></div>';
	const statut = (s, libelle) => '<span class="badge statut-' + esc(s) + '">' + esc(libelle || s) + '</span>';
	const barre = (p) => '<div class="d-flex align-items-center gap-2"><div class="progress flex-grow-1"><div class="progress-bar" style="width:' + p + '%"></div></div><span class="progress-label">' + p + ' %</span></div>';
	const entete = (titre, sous, action, lienRetour) => '<div class="page-header"><div>' + (lienRetour || '') + '<h1>' + esc(titre) + '</h1>' + (sous ? '<p class="subtitle">' + sous + '</p>' : '') + '</div>' + (action || '') + '</div>';
	const LIBELLES_STAGE = { PLANIFIE: 'Planifié', EN_COURS: 'En cours', TERMINE: 'Terminé', ANNULE: 'Annulé' };

	const options = (liste, valeur, libelle, choisi, premier) =>
		(premier ? '<option value="">' + esc(premier) + '</option>' : '') +
		liste.map((o) => '<option value="' + esc(o[valeur]) + '"' + (String(o[valeur]) === String(choisi) ? ' selected' : '') + '>' + esc(typeof libelle === 'function' ? libelle(o) : o[libelle]) + '</option>').join('');

	function flash(message, type = 'success') {
		const div = document.createElement('div');
		div.className = 'alert alert-' + type + ' flash';
		div.innerHTML = ic(type === 'success' ? 'check-circle-fill' : 'exclamation-triangle-fill') + '<span>' + esc(message) + '</span>';
		$('#flash').appendChild(div);
		setTimeout(() => { div.style.transition = 'opacity .5s'; div.style.opacity = 0; setTimeout(() => div.remove(), 500); }, type === 'success' ? 4500 : 9000);
	}

	/** Affiche l'erreur : sous les champs concernés (validation) ou dans un message. */
	function erreur(e, form) {
		console.error(e);
		if (form && form.dataset.form === 'login') {
			$('#login-alert').innerHTML = '<div class="alert alert-danger">' + ic('exclamation-triangle-fill') + esc(e.status === 401 ? 'Email ou mot de passe incorrect.' : e.message) + '</div>';
			return;
		}
		let affichee = false;
		if (form && e.champs) {
			form.querySelectorAll('.is-invalid').forEach((c) => c.classList.remove('is-invalid'));
			form.querySelectorAll('.invalid-feedback.api').forEach((c) => c.remove());
			Object.entries(e.champs).forEach(([champ, msg]) => {
				const el = form.elements[champ];
				if (!el) return;
				el.classList.add('is-invalid');
				const fb = document.createElement('div');
				fb.className = 'invalid-feedback api';
				fb.textContent = msg;
				(el.closest('.pwd-wrap') || el).insertAdjacentElement('afterend', fb);
				fb.style.display = 'block';
				affichee = true;
			});
		}
		if (!affichee) flash(e.message, 'danger');
	}

	/** Lit un formulaire : chaînes vides -> null, champs numériques convertis. */
	function lireFormulaire(form) {
		const data = {};
		new FormData(form).forEach((v, k) => { data[k] = typeof v === 'string' && v.trim() === '' ? null : v; });
		NOMBRES.forEach((k) => { if (data[k] != null) data[k] = Number(data[k]); });
		if (form.elements.soumettre) data.soumettre = form.elements.soumettre.checked;
		return data;
	}

	// ------------------------------------------------------------------ authentification / navigation

	function vueLogin() {
		$('#sidebar').classList.add('d-none');
		$('#main').className = '';
		$('#flash').innerHTML = '';
		$('#content').innerHTML = `
			<div class="login-page"><div class="login-box">
				<div class="logo">${ic('mortarboard-fill')}</div>
				<h1 class="h4 fw-bold mb-1">Gestion des stages</h1>
				<p class="text-muted mb-4">Connectez-vous pour accéder à votre espace <span class="badge tone-indigo">CSR</span></p>
				<div id="login-alert"></div>
				<form data-form="login">
					<div class="mb-3"><label class="form-label" for="email">Adresse email</label>
						<div class="input-group"><span class="input-group-text bg-white">${ic('envelope')}</span>
						<input class="form-control" type="text" id="email" name="email" placeholder="prenom.nom@iit.tn" required autofocus></div></div>
					<div class="mb-4"><label class="form-label" for="motDePasse">Mot de passe</label>
						<div class="input-group"><span class="input-group-text bg-white">${ic('lock')}</span>
						<input class="form-control" type="password" id="motDePasse" name="motDePasse" placeholder="••••••••" required></div></div>
					<button class="btn btn-primary w-100 py-2" type="submit">Se connecter ${ic('arrow-right')}</button>
				</form>
				<div class="demo-accounts mt-4">
					<div class="fw-semibold mb-1">${ic('magic')} Comptes de démonstration (cliquer pour remplir)</div>
					<button type="button" data-action="demo" data-u="admin@iit.tn" data-p="admin123">${ic('shield-check')} Administrateur — admin@iit.tn</button>
					<button type="button" data-action="demo" data-u="sami.bensalah@iit.tn" data-p="ens123">${ic('person-workspace')} Enseignant — sami.bensalah@iit.tn</button>
					<button type="button" data-action="demo" data-u="yassine.gharbi@iit.tn" data-p="etu123">${ic('person')} Étudiant — yassine.gharbi@iit.tn</button>
				</div>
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

	const LIBELLE_ROLE = { ADMIN: 'Administrateur pédagogique', ENSEIGNANT: 'Enseignant encadrant', ETUDIANT: 'Étudiant stagiaire' };
	const MENUS = {
		ADMIN: [['Pilotage', [['tableau', 'speedometer2', 'Tableau de bord'], ['stages', 'briefcase', 'Stages']]],
			['Annuaire', [['etudiants', 'people', 'Étudiants'], ['enseignants', 'person-workspace', 'Enseignants'], ['entreprises', 'buildings', 'Entreprises']]]],
		ENSEIGNANT: [['Encadrement', [['accueil', 'house-door', 'Accueil'], ['etudiants', 'people', 'Mes étudiants'], ['stages', 'briefcase', 'Stages encadrés']]]],
		ETUDIANT: [['Mon espace', [['stage', 'briefcase', 'Mon stage'], ['historique', 'clock-history', 'Historique']]]]
	};
	const PREMIERE = { ADMIN: 'tableau', ENSEIGNANT: 'accueil', ETUDIANT: 'stage' };
	// pages secondaires -> entrée du menu à surligner
	const PARENT = { 'stage-suivi': 'stages', reunion: 'stages' };

	function menuLateral(user, active) {
		const sections = (MENUS[user.role] || []).map(([titre, liens]) =>
			'<li class="sidebar-section">' + esc(titre) + '</li>' + liens.map(([cle, icone, lib]) =>
				'<li><a class="nav-link' + (cle === active ? ' active' : '') + '" href="#/' + cle + '">' + ic(icone) + '<span>' + esc(lib) + '</span></a></li>').join('')).join('');
		return `<a class="sidebar-brand" href="#/"><span class="logo">${ic('mortarboard-fill')}</span><span><strong>Gestion des stages</strong><small>Suivi des étudiants · CSR</small></span></a>
			<ul class="nav flex-column">${sections}</ul>
			<div class="sidebar-user">
				<div class="d-flex align-items-center gap-2 mb-2"><span class="avatar">${esc(user.nomComplet.charAt(0))}</span>
				<div><div class="name">${esc(user.nomComplet)}</div><div class="role">${esc(LIBELLE_ROLE[user.role] || user.role)}</div></div></div>
				<button class="btn btn-sm btn-logout w-100" data-action="logout">${ic('box-arrow-right')} Déconnexion</button>
			</div>`;
	}

	async function afficher() {
		const user = session.user;
		if (!user || !session.token) { vueLogin(); return; }
		const [route, a, b, c] = (location.hash.replace(/^#\/?/, '') || '').split('/');
		const courante = route || PREMIERE[user.role];
		const sidebar = $('#sidebar');
		sidebar.innerHTML = menuLateral(user, PARENT[courante] || courante);
		sidebar.classList.remove('d-none');
		$('#main').className = 'content';
		const vue = (VUES[user.role] || {})[courante];
		try {
			$('#content').innerHTML = vue ? await vue(a, b, c) : entete('Page introuvable', '', '', retour('#/', 'Retour à l’accueil')) + vide('search', 'Cette page n’existe pas.');
		} catch (e) {
			$('#content').innerHTML = '<div class="alert alert-danger">' + ic('exclamation-triangle-fill') + esc(e.message) + '</div>';
		}
	}

	// ------------------------------------------------------------------ vues ADMINISTRATEUR

	async function vueTableau() {
		const s = await api('GET', '/admin/statistiques');
		const statuts = Object.entries(s.stagesParStatut).map(([k, v]) => '<li class="list-group-item d-flex justify-content-between align-items-center">' + statut(k, LIBELLES_STAGE[k]) + '<strong>' + v + '</strong></li>').join('');
		const parEnt = s.stagesParEntreprise.map((e) => '<tr><td>' + esc(e.entreprise) + '</td><td class="text-end"><span class="badge tone-indigo">' + e.nombre + '</span></td></tr>').join('');
		return entete('Tableau de bord', 'Vue d’ensemble des stages et du suivi des étudiants.', '<a class="btn btn-primary" href="#/stages/nouveau">' + ic('plus-lg') + ' Nouveau stage</a>') + `
			<div class="row g-3 mb-4">
				${stat('people', 'indigo', s.totalEtudiants, 'Étudiants')}${stat('person-workspace', 'sky', s.totalEnseignants, 'Enseignants')}
				${stat('buildings', 'slate', s.totalEntreprises, 'Entreprises')}${stat('briefcase', 'green', s.totalStages, 'Stages')}
				${stat('person-exclamation', s.etudiantsSansEncadrant > 0 ? 'rose' : 'green', s.etudiantsSansEncadrant, 'Étudiants sans encadrant')}
				${stat('hourglass-split', 'amber', s.etapesAValider, 'Étapes à valider')}
				${stat('calendar-event', 'teal', s.reunionsPlanifiees, 'Réunions planifiées')}${stat('graph-up-arrow', 'violet', s.avancementMoyen + ' %', 'Avancement moyen')}
			</div>
			<div class="row g-3">
				<div class="col-lg-5"><div class="card h-100"><div class="card-header">${ic('pie-chart')}Stages par statut</div><ul class="list-group list-group-flush">${statuts}</ul></div></div>
				<div class="col-lg-7"><div class="card h-100"><div class="card-header">${ic('buildings')}Stages par entreprise</div>
					${parEnt ? '<table class="table mb-0"><tbody>' + parEnt + '</tbody></table>' : vide('inbox', 'Aucun stage enregistré')}</div></div>
			</div>`;
	}

	/** Configuration des écrans CRUD (liste + formulaire sur une page séparée, comme en SSR). */
	const btnIcone = (classe, action, id, icone, titre, endpoint) => '<button class="btn btn-sm ' + classe + '" data-action="' + action + '" data-id="' + id + '"' + (endpoint ? ' data-endpoint="' + endpoint + '"' : '') + ' title="' + titre + '">' + ic(icone) + '</button>';

	const CFG = {
		etudiants: {
			cle: 'etudiants', titre: 'Étudiants', sous: 'Gérez les étudiants et affectez leur enseignant encadrant.', ajouter: 'Ajouter un étudiant',
			nouveau: 'Nouvel étudiant', modifier: 'Modifier l’étudiant', retour: 'Retour aux étudiants', endpoint: '/admin/etudiants', iconeVide: 'people',
			vide: 'Aucun étudiant pour le moment', confirmation: 'Supprimer cet étudiant et ses stages ?',
			champs: () => [
				{ nom: 'nom', libelle: 'Nom', requis: true, largeur: 6 }, { nom: 'prenom', libelle: 'Prénom', requis: true, largeur: 6 },
				{ nom: 'email', libelle: 'Email', requis: true, largeur: 12 },
				{ nom: 'motDePasse', libelle: 'Mot de passe', type: 'password', requis: true, requisCreationSeulement: true, largeur: 12, libelleEdition: 'Nouveau mot de passe (laisser vide pour ne pas changer)' },
				{ nom: 'numeroEtudiant', libelle: 'N° étudiant', requis: true, largeur: 4 }, { nom: 'filiere', libelle: 'Filière', largeur: 4 }, { nom: 'niveau', libelle: 'Niveau', largeur: 4 }
			],
			entetes: ['Étudiant', 'N° étudiant', 'Filière', 'Enseignant encadrant'],
			cellules: (e, ctx) => [
				'<div class="fw-semibold">' + esc(nomComplet(e)) + '</div><small class="text-muted">' + esc(e.email) + '</small>',
				esc(e.numeroEtudiant),
				esc(e.filiere) + ' <small class="text-muted">' + esc(e.niveau) + '</small>',
				'<select class="form-select form-select-sm" style="min-width:240px" data-change="affecter" data-id="' + e.id + '">' + options(ctx.enseignants, 'id', nomComplet, e.encadrantId, '— non affecté —') + '</select>'
			]
		},
		enseignants: {
			cle: 'enseignants', titre: 'Enseignants', sous: 'Enseignants encadrants et nombre d’étudiants affectés.', ajouter: 'Ajouter un enseignant',
			nouveau: 'Nouvel enseignant', modifier: 'Modifier l’enseignant', retour: 'Retour aux enseignants', endpoint: '/admin/enseignants', iconeVide: 'person-workspace',
			vide: 'Aucun enseignant pour le moment', confirmation: 'Supprimer cet enseignant ?',
			champs: () => [
				{ nom: 'nom', libelle: 'Nom', requis: true, largeur: 6 }, { nom: 'prenom', libelle: 'Prénom', requis: true, largeur: 6 },
				{ nom: 'email', libelle: 'Email', requis: true, largeur: 12 },
				{ nom: 'motDePasse', libelle: 'Mot de passe', type: 'password', requis: true, requisCreationSeulement: true, largeur: 12, libelleEdition: 'Nouveau mot de passe (laisser vide pour ne pas changer)' },
				{ nom: 'departement', libelle: 'Département', largeur: 6 }, { nom: 'specialite', libelle: 'Spécialité', largeur: 6 }
			],
			entetes: ['Enseignant', 'Département', 'Spécialité', 'Étudiants'],
			cellules: (e) => [
				'<div class="fw-semibold">' + esc(nomComplet(e)) + '</div><small class="text-muted">' + esc(e.email) + '</small>',
				esc(e.departement), esc(e.specialite),
				'<a class="badge tone-indigo text-decoration-none" href="#/enseignants/' + e.id + '/etudiants">' + ic('people') + ' ' + e.nombreEtudiants + '</a>'
			]
		},
		entreprises: {
			cle: 'entreprises', titre: 'Entreprises d’accueil', sous: 'Entreprises qui accueillent les stagiaires.', ajouter: 'Ajouter une entreprise',
			nouveau: 'Nouvelle entreprise', modifier: 'Modifier l’entreprise', retour: 'Retour aux entreprises', endpoint: '/admin/entreprises', iconeVide: 'buildings',
			vide: 'Aucune entreprise pour le moment', confirmation: 'Supprimer cette entreprise ?',
			champs: () => [
				{ nom: 'nom', libelle: 'Nom', requis: true, largeur: 12 }, { nom: 'secteur', libelle: 'Secteur d’activité', largeur: 6 }, { nom: 'ville', libelle: 'Ville', largeur: 6 },
				{ nom: 'adresse', libelle: 'Adresse', largeur: 12 }, { nom: 'email', libelle: 'Email', largeur: 6 }, { nom: 'telephone', libelle: 'Téléphone', largeur: 6 },
				{ nom: 'siteWeb', libelle: 'Site web', largeur: 12 }
			],
			entetes: ['Entreprise', 'Secteur', 'Ville', 'Contact'],
			cellules: (e) => ['<div class="fw-semibold">' + esc(e.nom) + '</div>', esc(e.secteur), esc(e.ville), esc(e.email) + '<br><small class="text-muted">' + esc(e.telephone) + '</small>']
		},
		stages: {
			cle: 'stages', titre: 'Stages', sous: 'Tous les stages, leur statut et leur avancement.', ajouter: 'Ajouter un stage',
			nouveau: 'Nouveau stage', modifier: 'Modifier le stage', retour: 'Retour aux stages', endpoint: '/admin/stages', iconeVide: 'briefcase',
			vide: 'Aucun stage pour le moment', confirmation: 'Supprimer ce stage et tout son suivi ?',
			champs: (ctx) => [
				{ nom: 'etudiantId', libelle: 'Étudiant', type: 'select', requis: true, largeur: 6, creationSeulement: true, aide: 'L’étudiant d’un stage ne peut pas être modifié.',
					options: (l) => options(ctx.etudiants, 'id', (e) => nomComplet(e) + ' (' + e.numeroEtudiant + ')', l && l.etudiantId, '— choisir —') },
				{ nom: 'entrepriseId', libelle: 'Entreprise d’accueil', type: 'select', requis: true, largeur: 6, options: (l) => options(ctx.entreprises, 'id', 'nom', l && l.entrepriseId, '— choisir —') },
				{ nom: 'sujet', libelle: 'Sujet', requis: true, largeur: 12 },
				{ nom: 'description', libelle: 'Description', type: 'textarea', largeur: 12 },
				{ nom: 'dateDebut', libelle: 'Date de début', type: 'date', requis: true, largeur: 4 }, { nom: 'dateFin', libelle: 'Date de fin', type: 'date', requis: true, largeur: 4 },
				{ nom: 'statut', libelle: 'Statut', type: 'select', largeur: 4, options: (l) => options(Object.entries(LIBELLES_STAGE).map(([v, lib]) => ({ v, lib })), 'v', 'lib', l ? l.statut : 'PLANIFIE') },
				{ nom: 'tuteurNom', libelle: 'Tuteur en entreprise', largeur: 6 }, { nom: 'tuteurEmail', libelle: 'Email du tuteur', largeur: 6 }
			],
			entetes: ['Sujet', 'Étudiant', 'Entreprise', 'Encadrant', 'Période', 'Statut', 'Avancement'],
			cellules: (s) => [
				'<a class="fw-semibold text-decoration-none" href="#/stage-suivi/' + s.id + '">' + esc(s.sujet) + '</a>', esc(s.etudiantNom), esc(s.entrepriseNom), esc(s.encadrantNom || '—'),
				'<span class="small text-nowrap">' + dateFr(s.dateDebut) + ' → ' + dateFr(s.dateFin) + '</span>', statut(s.statut, s.statutLibelle), barre(s.avancementGlobal)
			],
			actionsSupp: (s) => '<a class="btn btn-sm btn-light-soft" href="#/stage-suivi/' + s.id + '" title="Voir le suivi">' + ic('eye') + '</a> '
		}
	};

	/** Liste ou formulaire selon l'URL : #/etudiants, #/etudiants/nouveau, #/etudiants/12/modifier. */
	async function vueCrud(cle, a, b) {
		const cfg = CFG[cle];
		if (cle === 'enseignants' && b === 'etudiants') return vueEtudiantsDeEnseignant(a);
		const ctx = {};
		const [lignes] = await Promise.all([
			api('GET', cfg.endpoint),
			cle === 'etudiants' ? api('GET', '/admin/enseignants').then((r) => { ctx.enseignants = r; }) : null,
			cle === 'stages' ? Promise.all([api('GET', '/admin/etudiants'), api('GET', '/admin/entreprises')]).then(([e, n]) => { ctx.etudiants = e; ctx.entreprises = n; }) : null
		]);
		if (a === 'nouveau') return formulaireCrud(cfg, null, ctx);
		if (b === 'modifier') {
			const ligne = lignes.find((l) => String(l.id) === a);
			if (!ligne) throw new ApiError(404, { detail: 'Ressource introuvable.' });
			return formulaireCrud(cfg, ligne, ctx);
		}
		const corps = lignes.map((l) => '<tr>' + cfg.cellules(l, ctx).map((c) => '<td>' + c + '</td>').join('') +
			'<td class="table-actions text-end">' + (cfg.actionsSupp ? cfg.actionsSupp(l) : '') +
			'<a class="btn btn-sm btn-outline-primary" href="#/' + cle + '/' + l.id + '/modifier" title="Modifier">' + ic('pencil') + '</a> ' +
			btnIcone('btn-outline-danger', 'crud-supprimer', l.id, 'trash', 'Supprimer', cfg.endpoint).replace('data-id', 'data-confirmation="' + esc(cfg.confirmation) + '" data-id') + '</td></tr>').join('');
		return entete(cfg.titre, cfg.sous, '<a class="btn btn-primary" href="#/' + cle + '/nouveau">' + ic('plus-lg') + ' ' + esc(cfg.ajouter) + '</a>') +
			'<div class="card"><div class="table-responsive"><table class="table table-hover align-middle mb-0"><thead><tr>' + cfg.entetes.map((h) => '<th>' + esc(h) + '</th>').join('') + '<th></th></tr></thead><tbody>' + corps + '</tbody></table></div>' +
			(lignes.length ? '' : vide(cfg.iconeVide, cfg.vide)) + '</div>';
	}

	function formulaireCrud(cfg, ligne, ctx) {
		const champs = cfg.champs(ctx).map((c) => {
			const val = ligne ? ligne[c.nom] : '';
			const requis = c.requis && !(c.requisCreationSeulement && ligne);
			const libelle = (ligne && c.libelleEdition) || c.libelle;
			const desactive = c.creationSeulement && ligne ? ' disabled' : '';
			let saisie;
			if (c.type === 'select') saisie = '<select class="form-select" name="' + c.nom + '"' + desactive + '>' + c.options(ligne) + '</select>';
			else if (c.type === 'textarea') saisie = '<textarea class="form-control" name="' + c.nom + '" rows="3">' + esc(val) + '</textarea>';
			else saisie = '<input class="form-control" type="' + (c.type || 'text') + '" name="' + c.nom + '" value="' + (c.type === 'password' ? '' : esc(val)) + '"' + (requis ? ' required' : '') + '>';
			return '<div class="col-md-' + c.largeur + ' mb-3"><label class="form-label">' + esc(libelle) + (requis ? ' *' : '') + '</label>' + saisie +
				(c.aide && ligne ? '<div class="form-text">' + esc(c.aide) + '</div>' : '') + '</div>';
		}).join('');
		return entete(ligne ? cfg.modifier : cfg.nouveau, 'Les champs marqués d’une étoile sont obligatoires.', '', retour('#/' + cfg.cle, cfg.retour)) + `
			<div class="card form-card"><div class="card-body p-4">
				<form data-form="crud" data-endpoint="${cfg.endpoint}" data-id="${ligne ? ligne.id : ''}" data-retour="${cfg.cle}">
					<div class="row">${champs}</div>
					<div class="form-actions"><button class="btn btn-primary" type="submit">${ic('check-lg')} Enregistrer</button>
					<a class="btn btn-outline-secondary" href="#/${cfg.cle}">Annuler</a></div>
				</form></div></div>`;
	}

	async function vueEtudiantsDeEnseignant(id) {
		const [ens, etudiants] = await Promise.all([api('GET', '/admin/enseignants/' + id), api('GET', '/admin/enseignants/' + id + '/etudiants')]);
		const lignes = etudiants.map((e) => '<tr><td><div class="fw-semibold">' + esc(nomComplet(e)) + '</div><small class="text-muted">' + esc(e.email) + '</small></td><td>' + esc(e.numeroEtudiant) + '</td><td>' + esc(e.filiere) + ' ' + esc(e.niveau || '') + '</td></tr>').join('');
		return entete('Étudiants de ' + nomComplet(ens), 'Étudiants encadrés par cet enseignant.', '', retour('#/enseignants', 'Retour aux enseignants')) +
			'<div class="card"><table class="table table-hover mb-0"><thead><tr><th>Étudiant</th><th>N° étudiant</th><th>Filière</th></tr></thead><tbody>' + lignes + '</tbody></table>' +
			(etudiants.length ? '' : vide('people', 'Aucun étudiant affecté à cet enseignant')) + '</div>';
	}

	// ------------------------------------------------------------------ vues ENSEIGNANT

	async function vueEnseignantAccueil() {
		const [aValider, reunions, etudiants, stages] = await Promise.all([api('GET', '/enseignant/etapes/a-valider'), api('GET', '/enseignant/reunions/prochaines'),
			api('GET', '/enseignant/etudiants'), api('GET', '/enseignant/stages')]);
		const lignesEtapes = aValider.map((e) => '<tr><td><strong>' + esc(e.titre) + '</strong></td><td><small>' + esc(e.commentaireEtudiant || '') + '</small></td><td class="text-end"><a class="btn btn-sm btn-primary" href="#/stage-suivi/' + e.stageId + '">Examiner</a></td></tr>').join('');
		const lignesReunions = reunions.map((r) => '<tr><td><strong>' + dateHeureFr(r.dateHeure) + '</strong></td><td>' + esc(r.lieu) + '<br><small>' + esc(r.ordreDuJour) + '</small></td><td class="text-end"><a class="btn btn-sm btn-light-soft" href="#/stage-suivi/' + r.stageId + '">Stage</a></td></tr>').join('');
		const prenom = session.user.nomComplet.split(' ')[0];
		return entete('Bonjour ' + prenom + ' 👋', 'Voici l’essentiel de votre encadrement.') + `
			<div class="row g-3 mb-4">${stat('people', 'indigo', etudiants.length, 'Étudiants encadrés')}${stat('briefcase', 'green', stages.length, 'Stages')}
				${stat('hourglass-split', 'amber', aValider.length, 'Étapes à valider')}${stat('calendar-event', 'teal', reunions.length, 'Réunions à venir')}</div>
			<div class="row g-4">
				<div class="col-lg-6"><div class="card h-100"><div class="card-header">${ic('hourglass-split')}Étapes en attente de validation</div>
					${lignesEtapes ? '<table class="table mb-0"><tbody>' + lignesEtapes + '</tbody></table>' : vide('check2-circle', 'Rien à valider pour le moment')}</div></div>
				<div class="col-lg-6"><div class="card h-100"><div class="card-header">${ic('calendar-event')}Prochaines réunions de suivi</div>
					${lignesReunions ? '<table class="table mb-0"><tbody>' + lignesReunions + '</tbody></table>' : vide('calendar-x', 'Aucune réunion planifiée')}</div></div>
			</div>`;
	}

	async function vueEnseignantEtudiants() {
		const liste = await api('GET', '/enseignant/etudiants');
		const lignes = liste.map((e) => '<tr><td><div class="fw-semibold">' + esc(nomComplet(e)) + '</div><small class="text-muted">' + esc(e.email) + '</small></td><td>' + esc(e.numeroEtudiant) + '</td><td>' + esc(e.filiere) + '</td><td>' + esc(e.niveau) + '</td></tr>').join('');
		return entete('Mes étudiants', 'Étudiants qui vous sont affectés.', '', retour('#/accueil', 'Retour à l’accueil')) +
			'<div class="card"><table class="table table-hover mb-0"><thead><tr><th>Étudiant</th><th>N° étudiant</th><th>Filière</th><th>Niveau</th></tr></thead><tbody>' + lignes + '</tbody></table>' +
			(liste.length ? '' : vide('people', 'Aucun étudiant ne vous est affecté pour le moment')) + '</div>';
	}

	async function vueListeStages(base, titre, sous, retourHref, retourLib, ouvrir) {
		const stages = await api('GET', base);
		const lignes = stages.map((s) => '<tr><td class="fw-semibold">' + esc(s.sujet) + '</td><td>' + esc(s.etudiantNom) + '</td><td>' + esc(s.entrepriseNom) + '</td><td class="small text-nowrap">' + dateFr(s.dateDebut) + ' → ' + dateFr(s.dateFin) + '</td><td>' + statut(s.statut, s.statutLibelle) + '</td><td style="min-width:150px">' + barre(s.avancementGlobal) + '</td><td class="text-end">' + (ouvrir ? '<a class="btn btn-sm btn-primary" href="#/stage-suivi/' + s.id + '">Ouvrir le suivi</a>' : '') + '</td></tr>').join('');
		return entete(titre, sous, '', retour(retourHref, retourLib)) +
			'<div class="card"><div class="table-responsive"><table class="table table-hover align-middle mb-0"><thead><tr><th>Sujet</th><th>Étudiant</th><th>Entreprise</th><th>Période</th><th>Statut</th><th>Avancement</th><th></th></tr></thead><tbody>' + lignes + '</tbody></table></div>' +
			(stages.length ? '' : vide('briefcase', 'Aucun stage')) + '</div>';
	}

	/** Formulaire de modification d'une réunion (compte rendu, statut) : #/reunion/<stage>/<reunion>. */
	async function vueReunion(idStage, idReunion) {
		const suivi = await api('GET', '/enseignant/stages/' + idStage + '/suivi');
		const r = suivi.reunions.find((x) => String(x.id) === idReunion);
		if (!r) throw new ApiError(404, { detail: 'Réunion introuvable.' });
		const statuts = [['PLANIFIEE', 'Planifiée'], ['TENUE', 'Tenue'], ['ANNULEE', 'Annulée']];
		return entete('Réunion de suivi', 'Stage de <strong>' + esc(suivi.stage.etudiantNom) + '</strong> — renseignez le compte rendu après la réunion.', '', retour('#/stage-suivi/' + idStage, 'Retour au suivi du stage')) + `
			<div class="card form-card"><div class="card-body p-4">
				<form data-form="reunion-modif" data-id="${r.id}" data-stage="${idStage}">
					<div class="row">
						<div class="col-md-6 mb-3"><label class="form-label">Date et heure *</label><input class="form-control" type="datetime-local" name="dateHeure" value="${esc(String(r.dateHeure).slice(0, 16))}" required></div>
						<div class="col-md-6 mb-3"><label class="form-label">Lieu ou lien visio</label><input class="form-control" name="lieu" value="${esc(r.lieu || '')}"></div>
					</div>
					<div class="mb-3"><label class="form-label">Ordre du jour</label><input class="form-control" name="ordreDuJour" value="${esc(r.ordreDuJour || '')}"></div>
					<div class="mb-3"><label class="form-label">Compte rendu</label><textarea class="form-control" rows="5" name="compteRendu">${esc(r.compteRendu || '')}</textarea></div>
					<div class="mb-3"><label class="form-label">Statut</label><select class="form-select" name="statut">${statuts.map(([v, l]) => '<option value="' + v + '"' + (v === r.statut ? ' selected' : '') + '>' + l + '</option>').join('')}</select></div>
					<div class="form-actions"><button class="btn btn-primary" type="submit">${ic('check-lg')} Enregistrer</button>
					<a class="btn btn-outline-secondary" href="#/stage-suivi/${idStage}">Annuler</a></div>
				</form></div></div>`;
	}

	// ------------------------------------------------------------------ vues ÉTUDIANT

	async function vueSuiviEtudiant() {
		try {
			return await vueSuivi();
		} catch (e) {
			if (e.status === 404) return entete('Mon stage') + '<div class="card"><div class="card-body">' + vide('briefcase', 'Aucun stage n’est encore associé à votre compte. Contactez l’administration pédagogique pour qu’elle l’enregistre.') + '</div></div>';
			throw e;
		}
	}

	async function vueHistorique() {
		const stages = await api('GET', '/etudiant/stages');
		const lignes = stages.map((s) => '<tr><td class="fw-semibold">' + esc(s.sujet) + '</td><td>' + esc(s.entrepriseNom) + '</td><td class="small text-nowrap">' + dateFr(s.dateDebut) + ' → ' + dateFr(s.dateFin) + '</td><td>' + statut(s.statut, s.statutLibelle) + '</td><td style="min-width:150px">' + barre(s.avancementGlobal) + '</td></tr>').join('');
		return entete('Historique de mes stages', '', '', retour('#/stage', 'Retour à mon stage')) +
			'<div class="card"><div class="table-responsive"><table class="table table-hover align-middle mb-0"><thead><tr><th>Sujet</th><th>Entreprise</th><th>Période</th><th>Statut</th><th>Avancement</th></tr></thead><tbody>' + lignes + '</tbody></table></div>' +
			(stages.length ? '' : vide('briefcase', 'Aucun stage enregistré')) + '</div>';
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
		const moi = session.user.nomComplet;
		const fond = ' bg-light bg-opacity-50';

		const etapes = suivi.etapes.map((e) => {
			let actions = '';
			if (etu && stageActif && e.statut !== 'VALIDEE' && e.statut !== 'SOUMISE') {
				actions = `<form class="row g-1 align-items-center" data-form="avancement" data-id="${e.id}">
					<div class="col-auto"><input class="form-control form-control-sm" style="width:74px" type="number" min="0" max="100" name="avancement" value="${e.avancement}" title="Avancement (%)"></div>
					<div class="col-auto form-check mb-0"><input class="form-check-input" type="checkbox" name="soumettre" id="sm${e.id}"><label class="form-check-label small" for="sm${e.id}">Soumettre</label></div>
					<div class="col-auto ms-auto"><button class="btn btn-sm btn-primary" type="submit">Déclarer</button></div>
					<div class="col-12"><input class="form-control form-control-sm" name="commentaire" placeholder="Commentaire" value="${esc(e.commentaireEtudiant || '')}"></div></form>`;
			}
			if (etu && e.statut === 'SOUMISE') actions = '<small class="text-muted">' + ic('hourglass-split') + ' En attente de validation par votre encadrant</small>';
			if (etu && e.statut === 'VALIDEE') actions = '<small class="text-success">' + ic('patch-check') + ' Étape validée</small>';
			if (ens && e.statut === 'SOUMISE') {
				actions = `<form class="d-flex gap-1 mb-1" data-form="validation" data-id="${e.id}"><input class="form-control form-control-sm" name="commentaire" placeholder="Commentaire">
					<button class="btn btn-sm btn-success" type="submit" name="accepte" value="true">${ic('check-lg')} Valider</button>
					<button class="btn btn-sm btn-outline-danger" type="submit" name="accepte" value="false">Refuser</button></form>`;
			}
			if (ens) actions += '<button class="btn btn-sm btn-link text-danger p-0" data-action="supprimer-etape" data-id="' + e.id + '">' + ic('trash') + ' Supprimer</button>';
			return '<tr><td><div class="etape-title">' + esc(e.titre) + '</div><small class="text-muted">' + esc(e.description || '') + '</small></td><td class="text-nowrap">' + dateFr(e.dateEcheance) + '</td><td>' + statut(e.statut, e.statutLibelle) + '</td><td style="min-width:140px">' + barre(e.avancement) + '</td><td><small>' + esc(e.commentaireEtudiant || '') + '</small>' + (e.commentaireEnseignant ? '<small class="d-block text-primary fst-italic">Encadrant : ' + esc(e.commentaireEnseignant) + '</small>' : '') + '</td><td>' + actions + '</td></tr>';
		}).join('');

		const livrables = suivi.livrables.map((l) => '<li class="list-group-item d-flex justify-content-between gap-2"><div><strong>' + esc(l.titre) + '</strong>' + (l.etapeTitre ? ' <span class="badge tone-indigo ms-1">' + esc(l.etapeTitre) + '</span>' : '') + '<br><small>' + esc(l.description || '') + '</small>' + (l.lien ? '<br><a class="small" href="' + esc(l.lien) + '" target="_blank" rel="noopener noreferrer">' + ic('box-arrow-up-right') + ' ' + esc(l.lien) + '</a>' : '') + '<br><small class="text-muted">Déposé le ' + dateHeureFr(l.dateDepot) + '</small></div>' + (etu ? '<button class="btn btn-sm btn-outline-danger align-self-start" data-action="supprimer-livrable" data-id="' + l.id + '" title="Supprimer">' + ic('trash') + '</button>' : '') + '</li>').join('');

		const reunions = suivi.reunions.map((r) => '<li class="list-group-item d-flex justify-content-between gap-2"><div>' + statut(r.statut, r.statutLibelle) + ' <strong class="ms-1">' + dateHeureFr(r.dateHeure) + '</strong> — ' + esc(r.lieu || '') + '<br><small>' + esc(r.ordreDuJour || '') + '</small>' + (r.compteRendu ? '<small class="d-block text-success">Compte rendu : ' + esc(r.compteRendu) + '</small>' : '') + '</div>' + (ens ? '<div class="text-nowrap"><a class="btn btn-sm btn-outline-primary" href="#/reunion/' + s.id + '/' + r.id + '" title="Modifier / compte rendu">' + ic('pencil') + '</a> <button class="btn btn-sm btn-outline-danger" data-action="supprimer-reunion" data-id="' + r.id + '" title="Supprimer">' + ic('trash') + '</button></div>' : '') + '</li>').join('');

		const observations = suivi.observations.map((o) => '<li class="list-group-item d-flex justify-content-between gap-2"><div><span class="badge type-' + esc(o.type) + '">' + esc(o.typeLibelle) + '</span> <span class="ms-1">' + esc(o.contenu) + '</span><br><small class="text-muted">' + esc(o.auteurNom) + ' — ' + dateHeureFr(o.dateCreation) + '</small></div>' + (ens && o.auteurNom === moi ? '<button class="btn btn-sm btn-outline-danger align-self-start" data-action="supprimer-observation" data-id="' + o.id + '" title="Supprimer">' + ic('trash') + '</button>' : '') + '</li>').join('');

		const formEtape = !ens ? '' : `<form class="row g-2 p-3 border-top${fond}" data-form="etape" data-stage="${s.id}"><div class="col-md-4"><input class="form-control form-control-sm" name="titre" placeholder="Titre de l'étape *" required></div><div class="col-md-4"><input class="form-control form-control-sm" name="description" placeholder="Description"></div><div class="col-md-2"><input class="form-control form-control-sm" type="date" name="dateEcheance"></div><div class="col-md-2"><button class="btn btn-sm btn-primary w-100">${ic('plus-lg')} Ajouter</button></div></form>`;
		const formLivrable = !(etu && stageActif) ? '' : `<form class="p-3 border-top${fond}" data-form="livrable" data-stage="${s.id}"><div class="row g-2"><div class="col-6"><input class="form-control form-control-sm" name="titre" placeholder="Titre *" required></div><div class="col-6"><select class="form-select form-select-sm" name="etapeId"><option value="">Étape concernée (facultatif)</option>${options(suivi.etapes, 'id', 'titre')}</select></div><div class="col-12"><input class="form-control form-control-sm" name="lien" placeholder="Lien (dépôt Git, drive, rapport...)"></div><div class="col-12"><input class="form-control form-control-sm" name="description" placeholder="Description"></div><div class="col-12"><button class="btn btn-sm btn-primary">${ic('upload')} Déposer le livrable</button></div></div></form>`;
		const formReunion = !ens ? '' : `<form class="p-3 border-top${fond}" data-form="reunion" data-stage="${s.id}"><div class="row g-2"><div class="col-6"><input class="form-control form-control-sm" type="datetime-local" name="dateHeure" required></div><div class="col-6"><input class="form-control form-control-sm" name="lieu" placeholder="Lieu ou lien visio"></div><div class="col-12"><input class="form-control form-control-sm" name="ordreDuJour" placeholder="Ordre du jour"></div><div class="col-12"><button class="btn btn-sm btn-primary">${ic('calendar-plus')} Planifier une réunion</button></div></div></form>`;
		const formObservation = !ens ? '' : `<form class="p-3 border-top${fond}" data-form="observation" data-stage="${s.id}"><div class="row g-2"><div class="col-md-3"><select class="form-select form-select-sm" name="type"><option value="OBSERVATION">Observation</option><option value="RECOMMANDATION">Recommandation</option></select></div><div class="col-md-7"><input class="form-control form-control-sm" name="contenu" placeholder="Contenu *" required></div><div class="col-md-2"><button class="btn btn-sm btn-primary w-100">${ic('send')} Ajouter</button></div></div></form>`;

		const lienRetour = role === 'ADMIN' ? retour('#/stages', 'Retour aux stages') : ens ? retour('#/stages', 'Retour aux stages encadrés') : retour('#/historique', 'Historique de mes stages');
		const modifier = role === 'ADMIN' ? '<a class="btn btn-light-soft" href="#/stages/' + s.id + '/modifier">' + ic('pencil') + ' Modifier le stage</a>' : '';
		const meta = (icone, k, v) => '<div class="col-md-6 col-xl-3"><div class="meta">' + ic(icone) + '<div><div class="k">' + k + '</div><div class="v">' + v + '</div></div></div></div>';
		return entete('Suivi du stage', '', modifier, lienRetour) + `
			<div class="card stage-hero mb-4"><div class="card-body p-4">
				<div class="d-flex justify-content-between align-items-start gap-3 flex-wrap">
					<div><h2 class="mb-1">${esc(s.sujet)}</h2><p class="text-muted mb-0">${esc(s.description || '')}</p></div>${statut(s.statut, s.statutLibelle)}</div>
				<div class="row g-3 mt-2">
					${meta('person', 'Étudiant', esc(s.etudiantNom))}${meta('buildings', 'Entreprise', esc(s.entrepriseNom))}
					${meta('person-workspace', 'Encadrant', esc(s.encadrantNom || 'Non affecté'))}${meta('calendar-range', 'Période', dateFr(s.dateDebut) + ' → ' + dateFr(s.dateFin))}
					${s.tuteurNom ? '<div class="col-12"><div class="meta">' + ic('person-badge') + '<div><div class="k">Tuteur en entreprise</div><div class="v">' + esc(s.tuteurNom) + ' <small class="text-muted fw-normal">' + esc(s.tuteurEmail || '') + '</small></div></div></div></div>' : ''}
				</div>
				<div class="mt-4"><div class="small fw-semibold text-muted mb-1">Avancement global</div>${barre(s.avancementGlobal)}</div>
			</div></div>
			<div class="card mb-4"><div class="card-header">${ic('list-check')}Étapes de progression</div>
				${etapes ? '<div class="table-responsive"><table class="table align-middle mb-0"><thead><tr><th>Étape</th><th>Échéance</th><th>Statut</th><th>Avancement</th><th>Commentaires</th><th style="min-width:280px">Actions</th></tr></thead><tbody>' + etapes + '</tbody></table></div>' : vide('list-check', 'Aucune étape définie pour ce stage')}
				${formEtape}</div>
			<div class="row g-4">
				<div class="col-lg-6"><div class="card h-100"><div class="card-header">${ic('folder2-open')}Livrables</div>
					${livrables ? '<ul class="list-group list-group-flush">' + livrables + '</ul>' : vide('folder2', 'Aucun livrable déposé')}${formLivrable}</div></div>
				<div class="col-lg-6"><div class="card h-100"><div class="card-header">${ic('calendar-event')}Réunions de suivi</div>
					${reunions ? '<ul class="list-group list-group-flush">' + reunions + '</ul>' : vide('calendar-x', 'Aucune réunion planifiée')}${formReunion}</div></div>
				<div class="col-12"><div class="card"><div class="card-header">${ic('chat-square-text')}Observations et recommandations de l'encadrant</div>
					${observations ? '<ul class="list-group list-group-flush">' + observations + '</ul>' : vide('chat-square', 'Aucune observation pour le moment')}${formObservation}</div></div>
			</div>`;
	}

	const VUES = {
		ADMIN: {
			tableau: vueTableau, stages: (a, b) => vueCrud('stages', a, b), etudiants: (a, b) => vueCrud('etudiants', a, b),
			enseignants: (a, b) => vueCrud('enseignants', a, b), entreprises: (a, b) => vueCrud('entreprises', a, b), 'stage-suivi': vueSuivi
		},
		ENSEIGNANT: {
			accueil: vueEnseignantAccueil, etudiants: vueEnseignantEtudiants, 'stage-suivi': vueSuivi, reunion: vueReunion,
			stages: () => vueListeStages('/enseignant/stages', 'Stages encadrés', 'Ouvrez un stage pour valider les étapes, planifier des réunions et laisser des observations.', '#/accueil', 'Retour à l’accueil', true)
		},
		ETUDIANT: { stage: vueSuiviEtudiant, historique: vueHistorique }
	};

	// ------------------------------------------------------------------ gestionnaires d'événements

	const FORMULAIRES = {
		login: connecter,
		crud: async (form) => {
			const id = form.dataset.id;
			await api(id ? 'PUT' : 'POST', form.dataset.endpoint + (id ? '/' + id : ''), lireFormulaire(form));
			flash(id ? 'Modification enregistrée.' : 'Enregistrement créé.');
			location.hash = '#/' + form.dataset.retour;
		},
		avancement: async (form) => {
			await api('PUT', '/etudiant/etapes/' + form.dataset.id + '/avancement', lireFormulaire(form));
			flash('Avancement déclaré.'); await afficher();
		},
		validation: async (form, submitter) => {
			const accepte = !!submitter && submitter.value === 'true';
			await api('PUT', '/enseignant/etapes/' + form.dataset.id + '/validation', { accepte, commentaire: lireFormulaire(form).commentaire });
			flash(accepte ? 'Étape validée.' : 'Étape refusée.'); await afficher();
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
		'reunion-modif': async (form) => {
			await api('PUT', '/enseignant/reunions/' + form.dataset.id, lireFormulaire(form));
			flash('Réunion enregistrée.');
			location.hash = '#/stage-suivi/' + form.dataset.stage;
		},
		observation: async (form) => {
			await api('POST', '/enseignant/stages/' + form.dataset.stage + '/observations', lireFormulaire(form));
			flash('Observation ajoutée.'); await afficher();
		}
	};

	const ACTIONS = {
		logout: () => deconnecter(),
		demo: (el) => { $('#email').value = el.dataset.u; $('#motDePasse').value = el.dataset.p; },
		'crud-supprimer': async (el) => {
			if (!confirm(el.dataset.confirmation || 'Confirmer la suppression ?')) return;
			await api('DELETE', el.dataset.endpoint + '/' + el.dataset.id);
			flash('Suppression effectuée.'); await afficher();
		},
		'supprimer-etape': async (el) => { if (confirm('Supprimer cette étape ?')) { await api('DELETE', '/enseignant/etapes/' + el.dataset.id); await afficher(); } },
		'supprimer-livrable': async (el) => { if (confirm('Supprimer ce livrable ?')) { await api('DELETE', '/etudiant/livrables/' + el.dataset.id); await afficher(); } },
		'supprimer-reunion': async (el) => { if (confirm('Supprimer cette réunion ?')) { await api('DELETE', '/enseignant/reunions/' + el.dataset.id); await afficher(); } },
		'supprimer-observation': async (el) => { if (confirm('Supprimer cette observation ?')) { await api('DELETE', '/enseignant/observations/' + el.dataset.id); await afficher(); } }
	};

	document.addEventListener('submit', async (e) => {
		const form = e.target.closest('form[data-form]');
		if (!form) return;
		e.preventDefault();
		try { await FORMULAIRES[form.dataset.form](form, e.submitter); } catch (err) { erreur(err, form); }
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

	window.addEventListener('hashchange', afficher);
	afficher();
})();
