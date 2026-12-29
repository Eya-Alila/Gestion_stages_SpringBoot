/* Ajoute un bouton "oeil" sur chaque champ mot de passe pour afficher / masquer la saisie. */
(function () {
	var OEIL = '<svg width="18" height="18" viewBox="0 0 16 16" fill="currentColor" aria-hidden="true"><path d="M16 8s-3-5.5-8-5.5S0 8 0 8s3 5.5 8 5.5S16 8 16 8M1.173 8a13 13 0 0 1 1.66-2.043C4.12 4.668 5.88 3.5 8 3.5s3.879 1.168 5.168 2.457A13 13 0 0 1 14.828 8q-.086.13-.195.288c-.335.48-.83 1.12-1.465 1.755C11.879 11.332 10.119 12.5 8 12.5s-3.879-1.168-5.168-2.457A13 13 0 0 1 1.172 8z"/><path d="M8 5.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5M4.5 8a3.5 3.5 0 1 1 7 0 3.5 3.5 0 0 1-7 0"/></svg>';
	var OEIL_BARRE = '<svg width="18" height="18" viewBox="0 0 16 16" fill="currentColor" aria-hidden="true"><path d="m10.79 12.912-1.614-1.615a3.5 3.5 0 0 1-4.474-4.474l-2.06-2.06C.938 6.278 0 8 0 8s3 5.5 8 5.5a7 7 0 0 0 2.79-.588M5.21 3.088A7 7 0 0 1 8 2.5c5 0 8 5.5 8 5.5s-.939 1.721-2.641 3.238l-2.062-2.062a3.5 3.5 0 0 0-4.474-4.474z"/><path d="M5.525 7.646a2.5 2.5 0 0 0 2.829 2.829zm4.95.708-2.829-2.83a2.5 2.5 0 0 1 2.829 2.829m3.171 6-12-12 .708-.708 12 12z"/></svg>';
	function ajouter(input) {
		if (input.dataset.oeil) return;
		input.dataset.oeil = '1';

		var bouton = document.createElement('button');
		bouton.type = 'button';
		bouton.className = 'pwd-toggle';
		bouton.setAttribute('aria-label', 'Afficher le mot de passe');
		bouton.title = 'Afficher / masquer le mot de passe';
		bouton.innerHTML = OEIL;

		var groupe = input.closest('.input-group');
		if (groupe) {
			bouton.classList.add('pwd-toggle-group');
			groupe.appendChild(bouton);
		} else {
			var enveloppe = document.createElement('div');
			enveloppe.className = 'pwd-wrap';
			input.parentNode.insertBefore(enveloppe, input);
			enveloppe.appendChild(input);
			enveloppe.appendChild(bouton);
		}

		bouton.addEventListener('click', function () {
			var visible = input.type === 'password';
			input.type = visible ? 'text' : 'password';
			bouton.innerHTML = visible ? OEIL_BARRE : OEIL;
			bouton.setAttribute('aria-label', visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe');
			input.focus();
		});
	}

	function balayer(racine) {
		(racine || document).querySelectorAll('input[type="password"]').forEach(ajouter);
	}

	document.addEventListener('DOMContentLoaded', function () {
		balayer(document);
		// formulaires ajoutés dynamiquement (client JavaScript)
		new MutationObserver(function () { balayer(document); }).observe(document.body, { childList: true, subtree: true });
	});
})();
