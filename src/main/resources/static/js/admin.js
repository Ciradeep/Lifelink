document.getElementById('logout-btn').addEventListener('click', logout);

async function loadStats() {
  const stats = await apiFetch('/admin/stats');
  const grid = document.getElementById('stats-grid');
  grid.textContent = '';
  const tiles = [
    ['Total donors', stats.totalDonors],
    ['Total hospitals', stats.totalHospitals],
    ['Pending', stats.pendingHospitals],
    ['Approved', stats.approvedHospitals],
    ['Blocked', stats.blockedHospitals],
  ];
  tiles.forEach(([label, value]) => {
    grid.appendChild(el('div', { class: 'stat-tile' }, [
      el('div', { class: 'value', text: String(value) }),
      el('div', { class: 'label', text: label }),
    ]));
  });
}

async function loadHospitals() {
  const status = document.getElementById('status-filter').value;
  const query = status ? ('&status=' + status) : '';
  const page = await apiFetch('/admin/hospitals?size=50' + query);
  const container = document.getElementById('hospitals-list');
  container.textContent = '';

  if (page.content.length === 0) {
    container.appendChild(el('div', { class: 'empty', text: 'No hospitals found.' }));
    return;
  }

  page.content.forEach(hospital => {
    const title = el('div', { class: 'title', text: hospital.name + ' (' + hospital.email + ')' });
    const meta = el('div', { class: 'meta', text: 'License: ' + hospital.licenseNo });
    const main = el('div', { class: 'main' }, [title, meta]);

    const actions = el('div', { class: 'actions' });
    actions.appendChild(el('span', { class: 'badge ' + hospital.approvalStatus, text: hospital.approvalStatus }));

    if (hospital.approvalStatus !== 'APPROVED') {
      const approveBtn = el('button', { class: 'small', text: 'Approve' });
      approveBtn.addEventListener('click', () => updateStatus(hospital.id, 'approve'));
      actions.appendChild(approveBtn);
    }
    if (hospital.approvalStatus !== 'BLOCKED') {
      const blockBtn = el('button', { class: 'small secondary', text: 'Block' });
      blockBtn.addEventListener('click', () => updateStatus(hospital.id, 'block'));
      actions.appendChild(blockBtn);
    }

    container.appendChild(el('div', { class: 'list-item' }, [main, actions]));
  });
}

async function updateStatus(hospitalId, action) {
  try {
    await apiFetch('/admin/hospitals/' + hospitalId + '/' + action, { method: 'PATCH' });
    await Promise.all([loadHospitals(), loadStats()]);
  } catch (err) {
    alert(err.message);
  }
}

document.getElementById('refresh-btn').addEventListener('click', loadHospitals);
document.getElementById('status-filter').addEventListener('change', loadHospitals);

(async function init() {
  const ok = await ensureSession('ADMIN');
  if (!ok) return;
  loadStats();
  loadHospitals();
})();
