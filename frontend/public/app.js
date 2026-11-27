const el = (id) => document.getElementById(id);
const username = el('username');
const password = el('password');
const details = el('chambre-details');
const roomEmpty = el('room-empty');
const access = el('gateway-access');
const indicator = el('gateway-indicator');
const statusButton = el('status-button');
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

navLinks.forEach((link) => el(link.dataset.view + '-title').tabIndex = -1);
window.addEventListener('hashchange', () => showView(true));
showView();

for (const field of [username, password]) {
  field.addEventListener('input', () => {
    delete indicator.dataset.state;
    feedback(el('gateway-status'), '', 'pending');
  });
}

const errors = {
  400: 'Vérifie les données saisies.',
  401: 'Identifiants Gateway incorrects.',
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

async function callApi(authorization, path, method = 'GET', payload) {
  const headers = { Authorization: authorization };
  if (payload !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch(path, {
    method, headers, body: JSON.stringify(payload), credentials: 'omit'
  });
  if (!response.ok) {
    throw new Error('HTTP ' + response.status + ' · ' +
      (errors[response.status] || 'La requête a échoué.'));
  }
  const body = await response.json().catch(() => null);
  return { status: response.status, body };
}

async function run(target, task) {
  if (busy) return;
  if (!username.validity.valid || !password.validity.valid) access.open = true;
  if (!username.reportValidity() || !password.reportValidity()) return;
  const bytes = new TextEncoder().encode(username.value + ':' + password.value);
  const authorization = 'Basic ' + btoa(Array.from(bytes, (byte) => String.fromCharCode(byte)).join(''));
  busy = true;
  actionButtons.forEach((button) => { button.disabled = true; });
  feedback(target, 'Requête en cours…', 'pending');
  try {
    feedback(target, await task(authorization), 'success');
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
    run(form.querySelector('.feedback'), (auth) => task(auth, fields));
  });
}

async function readRoom(auth, id) {
  const { body } = await callApi(auth, '/api/chambres/get?idChambre=' + id);
  if (!body || Number(body.idChambre) !== id || !Object.hasOwn(body, 'blocId') ||
      body.numeroChambre == null || typeof body.typeChambre !== 'string') {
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

statusButton.addEventListener('click', () => {
  run(el('gateway-status'), async (auth) => {
    delete indicator.dataset.state;
    try {
      const { status, body } = await callApi(auth, '/api/chambres/status');
      indicator.dataset.state = 'success';
      const instance = ['string', 'number'].includes(typeof body?.port) ? ' · Instance Chambre sur le port ' + body.port : '';
      return 'HTTP ' + status + ' · Gateway accessible' + instance + '.';
    } catch (error) {
      indicator.dataset.state = 'error';
      throw error;
    }
  });
});

bindForm('bloc-form', async (auth, fields) => {
  el('bloc-details').hidden = true;
  const nomBloc = fields.get('nomBloc').trim();
  if (!nomBloc) throw new Error('Saisis le nom du bloc.');
  const { status, body } = await callApi(auth, '/api/blocs/add', 'POST', {
    nomBloc, capaciteBloc: Number(fields.get('capaciteBloc'))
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

bindForm('chambre-form', async (auth, fields) => {
  const { status, body } = await callApi(auth, '/api/chambres/add', 'POST', {
    numeroChambre: Number(fields.get('numeroChambre')), typeChambre: fields.get('typeChambre')
  });
  if (body?.idChambre != null) {
    el('affectation-form').elements.idChambre.value = body.idChambre;
    el('consultation-form').elements.idChambre.value = body.idChambre;
  }
  return 'HTTP ' + status + ' · Chambre créée.' + (body?.idChambre != null ? ' ID ' + body.idChambre + '.' : '');
});

bindForm('consultation-form', async (auth, fields) => {
  details.hidden = true;
  roomEmpty.hidden = true;
  displayRoom(await readRoom(auth, idFrom(fields, 'idChambre')));
  return 'Chambre consultée.';
});

bindForm('affectation-form', async (auth, fields) => {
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
  const { status } = await callApi(auth, '/api/blocs/affecter-chambre-bloc?idBloc=' + idBloc, 'PUT', [idChambre]);
  consultation.elements.idChambre.value = idChambre;

  let room;
  try {
    room = await readRoom(auth, idChambre);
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
