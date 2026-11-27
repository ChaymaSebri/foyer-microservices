const el = (id) => document.getElementById(id);
const details = el('chambre-details');
const roomEmpty = el('room-empty');
const actionButtons = document.querySelectorAll('button');
const navLinks = document.querySelectorAll('[data-view]');
const roomTypes = { SIMPLE: 'Simple', DOUBLE: 'Double', TRIPLE: 'Triple' };
let busy = false;

function showView(moveFocus = false) {
  const view = location.hash === '#chambres' ? 'chambres' : 'blocs';

  navLinks.forEach((link) => {
    const active = link.dataset.view === view;
    el(link.dataset.view).hidden = !active;
    if (active) link.setAttribute('aria-current', 'page');
    else link.removeAttribute('aria-current');
  });

  const heading = el(view + '-title');
  document.title = heading.textContent + ' | Foyer';
  if (moveFocus) heading.focus();
}

navLinks.forEach((link) => {
  el(link.dataset.view + '-title').tabIndex = -1;
});
window.addEventListener('hashchange', () => showView(true));
showView();

const errors = {
  400: 'Vérifie les données saisies.',
  401: 'Vérifie les identifiants Gateway configurés côté serveur.',
  403: 'Accès refusé par la Gateway.',
  404: 'Ressource introuvable.',
  409: 'Conflit avec une donnée existante.',
  429: 'Trop de requêtes. Réessaie dans un instant.',
  502: 'Gateway inaccessible. Vérifie qu’elle est démarrée.',
  503: 'Service temporairement indisponible.',
  504: 'Le délai de réponse de la Gateway est dépassé.'
};

function feedback(target, text, state) {
  target.textContent = text;
  target.dataset.state = state;
}

async function callApi(path, method = 'GET', payload) {
  const options = { method, credentials: 'omit' };

  if (payload !== undefined) {
    options.headers = { 'Content-Type': 'application/json' };
    options.body = JSON.stringify(payload);
  }

  const response = await fetch(path, options);

  if (!response.ok) {
    throw new Error(
      'HTTP ' + response.status + ' · ' +
      (errors[response.status] || 'La requête a échoué.')
    );
  }

  const body = response.status === 204
    ? null
    : await response.json().catch(() => null);

  return { status: response.status, body };
}

async function run(target, task) {
  if (busy) return;

  busy = true;
  actionButtons.forEach((button) => { button.disabled = true; });
  feedback(target, 'Requête en cours…', 'pending');

  try {
    feedback(target, await task(), 'success');
  } catch (error) {
    feedback(target, error.message, 'error');
  } finally {
    busy = false;
    actionButtons.forEach((button) => { button.disabled = false; });
  }
}

function idFrom(fields, name) {
  const value = Number(fields.get(name));
  if (!Number.isSafeInteger(value) || value < 1) {
    throw new Error('Saisis un identifiant entier entre 1 et ' + Number.MAX_SAFE_INTEGER + '.');
  }
  return value;
}

function bindForm(id, task) {
  const form = el(id);
  form.addEventListener('submit', (event) => {
    event.preventDefault();
    const fields = new FormData(form);
    run(form.querySelector('.feedback'), () => task(fields));
  });
}

async function readRoom(id) {
  const { body } = await callApi('/api/chambres/get?idChambre=' + id);

  if (
    !body ||
    Number(body.idChambre) !== id ||
    !Object.hasOwn(body, 'blocId') ||
    body.numeroChambre == null ||
    typeof body.typeChambre !== 'string'
  ) {
    throw new Error('La réponse du service Chambre est inattendue.');
  }

  return body;
}

function displayRoom(room) {
  el('room-id').textContent = room.idChambre;
  el('room-number').textContent = room.numeroChambre;
  el('room-type').textContent = roomTypes[room.typeChambre] || room.typeChambre;

  const assigned = room.blocId !== null;
  el('room-bloc').textContent = assigned ? 'Bloc ' + room.blocId : 'Non affectée';
  el('room-bloc').dataset.assigned = assigned;
  roomEmpty.hidden = true;
  details.hidden = false;
}

bindForm('bloc-form', async (fields) => {
  el('bloc-details').hidden = true;

  const nomBloc = fields.get('nomBloc').trim();
  if (!nomBloc) throw new Error('Saisis le nom du bloc.');

  const { status, body } = await callApi('/api/blocs/add', 'POST', {
    nomBloc,
    capaciteBloc: Number(fields.get('capaciteBloc'))
  });

  if (body?.idBloc != null) {
    el('affectation-form').elements.idBloc.value = body.idBloc;
    el('created-bloc-id').textContent = body.idBloc;
    el('created-bloc-name').textContent = body.nomBloc ?? nomBloc;
    el('created-bloc-capacity').textContent = body.capaciteBloc ?? fields.get('capaciteBloc');
    el('bloc-details').hidden = false;
  }

  return 'HTTP ' + status + ' · Bloc créé.';
});

bindForm('chambre-form', async (fields) => {
  const { status, body } = await callApi('/api/chambres/add', 'POST', {
    numeroChambre: Number(fields.get('numeroChambre')),
    typeChambre: fields.get('typeChambre')
  });

  if (body?.idChambre != null) {
    el('affectation-form').elements.idChambre.value = body.idChambre;
    el('consultation-form').elements.idChambre.value = body.idChambre;
  }

  const id = body?.idChambre != null ? ' ID ' + body.idChambre + '.' : '';
  return 'HTTP ' + status + ' · Chambre créée.' + id;
});

bindForm('consultation-form', async (fields) => {
  details.hidden = true;
  roomEmpty.hidden = true;
  displayRoom(await readRoom(idFrom(fields, 'idChambre')));
  return 'Chambre consultée.';
});

bindForm('affectation-form', async (fields) => {
  const assignment = el('assignment-details');
  const roomLink = el('room-link');
  assignment.hidden = true;
  roomLink.hidden = true;

  const idBloc = idFrom(fields, 'idBloc');
  const idChambre = idFrom(fields, 'idChambre');
  details.hidden = true;
  roomEmpty.hidden = false;

  const consultation = el('consultation-form');
  feedback(consultation.querySelector('.feedback'), '', 'pending');

  const { status } = await callApi(
    '/api/blocs/affecter-chambre-bloc?idBloc=' + idBloc,
    'PUT',
    [idChambre]
  );
  consultation.elements.idChambre.value = idChambre;

  let room;
  try {
    room = await readRoom(idChambre);
  } catch (error) {
    throw new Error('HTTP ' + status + ' · Affectation acceptée. Relecture impossible. ' + error.message);
  }

  displayRoom(room);
  if (Number(room.blocId) !== idBloc) {
    throw new Error('HTTP ' + status + ' · Affectation acceptée. La relecture indique un rattachement différent.');
  }

  el('assigned-room').textContent = room.numeroChambre + ' (ID ' + idChambre + ')';
  el('assigned-bloc').textContent = 'Bloc ' + idBloc;
  assignment.hidden = false;
  roomLink.hidden = false;
  return 'HTTP ' + status + ' · Affectation confirmée.';
});