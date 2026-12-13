document.getElementById('logout-btn').addEventListener('click', logout);

let currentResponsesClient = null;

async function loadProfile() {
  const profile = await apiFetch('/hospitals/me');
  document.getElementById('who').textContent = profile.name + ' (' + profile.email + ')';
  document.getElementById('p-name').value = profile.name;
  document.getElementById('p-phone').value = profile.phone;
  document.getElementById('p-address').value = profile.address;
  document.getElementById('p-license').value = profile.licenseNo;
  document.getElementById('p-lat').value = profile.latitude;
  document.getElementById('p-lng').value = profile.longitude;

  const banner = document.getElementById('approval-banner');
  banner.textContent = '';
  const raiseBtn = document.getElementById('raise-btn');
  if (profile.approvalStatus !== 'APPROVED') {
    banner.appendChild(el('div', {
      class: 'banner',
      text: profile.approvalStatus === 'BLOCKED'
        ? 'Your hospital account has been blocked by an admin. You cannot raise requests.'
        : 'Your hospital is pending admin approval. You cannot raise requests yet.',
    }));
    raiseBtn.disabled = true;
  } else {
    raiseBtn.disabled = false;
  }
}

document.getElementById('profile-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('profile-msg');
  showMsg(msg, '', '');
  try {
    await apiFetch('/hospitals/me', {
      method: 'PUT',
      body: JSON.stringify({
        name: document.getElementById('p-name').value,
        address: document.getElementById('p-address').value,
        phone: document.getElementById('p-phone').value,
        licenseNo: document.getElementById('p-license').value,
        latitude: parseFloat(document.getElementById('p-lat').value),
        longitude: parseFloat(document.getElementById('p-lng').value),
      }),
    });
    showMsg(msg, 'Profile saved.', 'success');
  } catch (err) {
    showMsg(msg, err.message, 'error');
  }
});

document.getElementById('request-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('request-msg');
  showMsg(msg, '', '');
  const radius = document.getElementById('r-radius').value;
  const expires = document.getElementById('r-expires').value;
  try {
    await apiFetch('/requests', {
      method: 'POST',
      body: JSON.stringify({
        bloodGroup: document.getElementById('r-bloodgroup').value,
        unitsNeeded: parseInt(document.getElementById('r-units').value, 10),
        radiusKm: radius ? parseFloat(radius) : null,
        expiresInHours: expires ? parseInt(expires, 10) : null,
        notes: document.getElementById('r-notes').value || null,
      }),
    });
    showMsg(msg, 'Request raised - matching donors have been alerted.', 'success');
    document.getElementById('request-form').reset();
    await loadRequests();
  } catch (err) {
    showMsg(msg, err.message, 'error');
  }
});

async function loadRequests() {
  const status = document.getElementById('status-filter').value;
  const query = status ? ('&status=' + status) : '';
  const page = await apiFetch('/requests?size=50' + query);
  const container = document.getElementById('requests-list');
  container.textContent = '';

  if (page.content.length === 0) {
    container.appendChild(el('div', { class: 'empty', text: 'No requests yet.' }));
    return;
  }

  page.content.forEach(req => {
    const title = el('div', { class: 'title', text: '#' + req.id + ' · ' + req.bloodGroup + ' · ' + req.unitsNeeded + ' unit(s)' });
    const metaText = 'Created ' + formatDate(req.createdAt) + ' · expires ' + formatDate(req.expiresAt)
      + (req.notes ? ' · ' + req.notes : '');
    const meta = el('div', { class: 'meta', text: metaText });
    const main = el('div', { class: 'main' }, [title, meta]);

    const actions = el('div', { class: 'actions' });
    actions.appendChild(el('span', { class: 'badge ' + req.status, text: req.status }));

    const viewBtn = el('button', { class: 'small secondary', text: 'View responses' });
    viewBtn.addEventListener('click', () => openResponses(req.id));
    actions.appendChild(viewBtn);

    if (req.status === 'OPEN') {
      const fulfillBtn = el('button', { class: 'small', text: 'Mark fulfilled' });
      fulfillBtn.addEventListener('click', () => closeRequest(req.id, 'FULFILLED'));
      const cancelBtn = el('button', { class: 'small secondary', text: 'Cancel' });
      cancelBtn.addEventListener('click', () => closeRequest(req.id, 'CANCELLED'));
      actions.appendChild(fulfillBtn);
      actions.appendChild(cancelBtn);
    }

    container.appendChild(el('div', { class: 'list-item' }, [main, actions]));
  });
}

async function closeRequest(requestId, status) {
  try {
    await apiFetch('/requests/' + requestId + '/close', {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    });
    await loadRequests();
  } catch (err) {
    alert(err.message);
  }
}

async function loadResponses(requestId) {
  const page = await apiFetch('/requests/' + requestId + '/responses?size=50');
  const container = document.getElementById('responses-list');
  container.textContent = '';

  if (page.content.length === 0) {
    container.appendChild(el('div', { class: 'empty', text: 'No responses yet.' }));
    return;
  }

  page.content.forEach(resp => {
    const titleText = resp.donorName + ' (' + resp.donorBloodGroup + ')' + (resp.donorPhone ? ' · ' + resp.donorPhone : '');
    const title = el('div', { class: 'title', text: titleText });
    const meta = el('div', { class: 'meta', text: formatDate(resp.respondedAt) });
    const main = el('div', { class: 'main' }, [title, meta]);
    const badge = el('div', { class: 'actions' }, [el('span', { class: 'badge ' + resp.decision, text: resp.decision })]);
    container.appendChild(el('div', { class: 'list-item' }, [main, badge]));
  });
}

function openResponses(requestId) {
  document.getElementById('responses-section').style.display = 'block';
  document.getElementById('responses-request-id').textContent = requestId;
  loadResponses(requestId);

  if (currentResponsesClient) {
    currentResponsesClient.deactivate();
  }
  const status = document.getElementById('ws-status');
  currentResponsesClient = subscribeRequestResponses(requestId, () => {
    status.textContent = 'New response received live';
    setTimeout(() => { status.textContent = ''; }, 4000);
    loadResponses(requestId);
  });
}

document.getElementById('refresh-requests-btn').addEventListener('click', loadRequests);
document.getElementById('status-filter').addEventListener('change', loadRequests);

(async function init() {
  const ok = await ensureSession('HOSPITAL');
  if (!ok) return;
  loadProfile();
  loadRequests();
})();
