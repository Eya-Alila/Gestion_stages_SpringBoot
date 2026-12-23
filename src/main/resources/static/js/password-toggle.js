/* Ajoute un bouton "oeil" sur chaque champ mot de passe pour afficher / masquer la saisie. */
(function () {
	function ajouter(input) {
		if (input.dataset.oeil) return;
		input.dataset.oeil = '1';

		var bouton = document.createElement('button');
		bouton.type = 'button';
		bouton.className = 'pwd-toggle';
		bouton.setAttribute('aria-label', 'Afficher le mot de passe');
		bouton.title = 'Afficher / masquer le mot de passe';
		bouton.innerHTML = '<i class="bi bi-eye"></i>';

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
			bouton.querySelector('i').className = 'bi ' + (visible ? 'bi-eye-slash' : 'bi-eye');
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
