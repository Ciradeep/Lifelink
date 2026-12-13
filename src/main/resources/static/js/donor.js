document.getElementById('logout-btn').addEventListener('click', logout);

async function loadProfile() {
  const profile = await apiFetch('/donors/me');
  document.getElementById('who').textContent = profile.fullName + ' (' + profile.email + ')';
  document.getElementById('p-fullname').value = profile.fullName;
  document.getElementById('p-phone').value = profile.phone;
  document.getElementById('p-bloodgroup').value = profile.bloodGroup;
  document.getElementById('p-lat').value = profile.latitude;
  document.getElementById('p-lng').value = profile.longitude;
  document.getElementById('p-last-donation').value = profile.lastDonationDate || '';
  document.getElementById('available-checkbox').checked = profile.available;
}

document.getElementById('profile-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('profile-msg');
  showMsg(msg, '', '');
  try {
    await apiFetch('/donors/me', {
      method: 'PUT',
      body: JSON.stringify({
        fullName: document.getElementById('p-fullname').value,
        phone: document.getElementById('p-phone').value,
        bloodGroup: document.getElementById('p-bloodgroup').value,
        latitude: parseFloat(document.getElementById('p-lat').value),
        longitude: parseFloat(document.getElementById('p-lng').value),
        lastDonationDate: document.getElementById('p-last-donation').value || null,
      }),
    });
    showMsg(msg, 'Profile saved.', 'success');
  } catch (err) {
    showMsg(msg, err.message, 'error');
  }
});

document.getElementById('available-checkbox').addEventListener('change', async (e) => {
  const msg = document.getElementById('availability-msg');
  showMsg(msg, '', '');
  try {
    await apiFetch('/donors/me/availability', {
      method: 'PATCH',
      body: JSON.stringify({ available: e.target.checked }),
    });
    showMsg(msg, 'Saved.', 'success');
  } catch (err) {
    e.target.checked = !e.target.checked;
    showMsg(msg, err.message, 'error');
  }
});

async function loadAlerts() {
  const page = await apiFetch('/donors/me/alerts?status=OPEN&size=50');
  const container = document.getElementById('alerts-list');
  container.textContent = '';

  if (page.content.length === 0) {
    container.appendChild(el('div', { class: 'empty', text: 'No open alerts right now.' }));
    return;
  }

  page.content.forEach(alert => {
    const title = el('div', { class: 'title', text: alert.hospitalName + ' needs ' + alert.bloodGroup + ' (' + alert.unitsNeeded + ' unit(s))' });
    const meta = el('div', {
      class: 'meta',
      text: alert.distanceKm + ' km away · requested ' + formatDate(alert.createdAt),
    });
    const main = el('div', { class: 'main' }, [title, meta]);

    const actions = el('div', { class: 'actions' });
    if (alert.canRespond) {
      const acceptBtn = el('button', { class: 'small', text: 'Accept' });
      acceptBtn.addEventListener('click', () => respond(alert.alertId, 'ACCEPTED'));
      const declineBtn = el('button', { class: 'small secondary', text: 'Decline' });
      declineBtn.addEventListener('click', () => respond(alert.alertId, 'DECLINED'));
      actions.appendChild(acceptBtn);
      actions.appendChild(declineBtn);
    } else {
      actions.appendChild(el('span', { class: 'empty', text: 'Already responded' }));
    }

    container.appendChild(el('div', { class: 'list-item' }, [main, actions]));
  });
}

async function respond(alertId, decision) {
  try {
    await apiFetch('/alerts/' + alertId + '/respond', {
      method: 'POST',
      body: JSON.stringify({ decision }),
    });
    await loadAlerts();
    await loadHistory();
  } catch (err) {
    alert(err.message);
  }
}

async function loadHistory() {
  const page = await apiFetch('/donors/me/responses?size=50');
  const container = document.getElementById('history-list');
  container.textContent = '';

  if (page.content.length === 0) {
    container.appendChild(el('div', { class: 'empty', text: 'No responses yet.' }));
    return;
  }

  page.content.forEach(item => {
    const title = el('div', { class: 'title', text: item.hospitalName });
    const meta = el('div', { class: 'meta', text: formatDate(item.respondedAt) });
    const main = el('div', { class: 'main' }, [title, meta]);
    const badges = el('div', { class: 'actions' }, [
      el('span', { class: 'badge ' + item.decision, text: item.decision }),
      el('span', { class: 'badge ' + item.requestStatus, text: item.requestStatus }),
    ]);
    container.appendChild(el('div', { class: 'list-item' }, [main, badges]));
  });
}

document.getElementById('refresh-history-btn').addEventListener('click', loadHistory);

(async function init() {
  const ok = await ensureSession('DONOR');
  if (!ok) return;

  subscribeDonorAlerts(() => {
    const status = document.getElementById('ws-status');
    status.textContent = 'New alert received live';
    setTimeout(() => { status.textContent = ''; }, 4000);
    loadAlerts();
  });

  loadProfile();
  loadAlerts();
  loadHistory();
})();
