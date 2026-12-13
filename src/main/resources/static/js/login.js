const tabs = {
  login: { btn: document.getElementById('tab-login'), form: document.getElementById('login-form') },
  donor: { btn: document.getElementById('tab-register-donor'), form: document.getElementById('register-donor-form') },
  hospital: { btn: document.getElementById('tab-register-hospital'), form: document.getElementById('register-hospital-form') },
};

function showTab(name) {
  Object.entries(tabs).forEach(([key, t]) => {
    t.form.style.display = key === name ? 'block' : 'none';
    t.btn.classList.toggle('active', key === name);
  });
}

tabs.login.btn.addEventListener('click', () => showTab('login'));
tabs.donor.btn.addEventListener('click', () => showTab('donor'));
tabs.hospital.btn.addEventListener('click', () => showTab('hospital'));

document.getElementById('login-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('login-msg');
  showMsg(msg, '', '');
  try {
    const result = await apiFetch('/auth/login', {
      method: 'POST',
      body: JSON.stringify({
        email: document.getElementById('login-email').value,
        password: document.getElementById('login-password').value,
      }),
    });
    setSession(result.accessToken, result.role);
    if (result.role === 'DONOR') window.location.href = '/donor.html';
    else if (result.role === 'HOSPITAL') window.location.href = '/hospital.html';
    else window.location.href = '/admin.html';
  } catch (err) {
    showMsg(msg, err.message, 'error');
  }
});

function wireLocationButton(buttonId, latId, lngId) {
  document.getElementById(buttonId).addEventListener('click', () => {
    if (!navigator.geolocation) return;
    navigator.geolocation.getCurrentPosition((pos) => {
      document.getElementById(latId).value = pos.coords.latitude.toFixed(6);
      document.getElementById(lngId).value = pos.coords.longitude.toFixed(6);
    });
  });
}
wireLocationButton('d-use-location', 'd-lat', 'd-lng');
wireLocationButton('h-use-location', 'h-lat', 'h-lng');

document.getElementById('register-donor-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('register-donor-msg');
  showMsg(msg, '', '');
  try {
    await apiFetch('/auth/register/donor', {
      method: 'POST',
      body: JSON.stringify({
        email: document.getElementById('d-email').value,
        password: document.getElementById('d-password').value,
        fullName: document.getElementById('d-fullname').value,
        phone: document.getElementById('d-phone').value,
        bloodGroup: document.getElementById('d-bloodgroup').value,
        latitude: parseFloat(document.getElementById('d-lat').value),
        longitude: parseFloat(document.getElementById('d-lng').value),
      }),
    });
    showMsg(msg, 'Registered! You can log in now.', 'success');
    document.getElementById('login-email').value = document.getElementById('d-email').value;
    showTab('login');
  } catch (err) {
    showMsg(msg, err.message, 'error');
  }
});

document.getElementById('register-hospital-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('register-hospital-msg');
  showMsg(msg, '', '');
  try {
    await apiFetch('/auth/register/hospital', {
      method: 'POST',
      body: JSON.stringify({
        email: document.getElementById('h-email').value,
        password: document.getElementById('h-password').value,
        name: document.getElementById('h-name').value,
        address: document.getElementById('h-address').value,
        phone: document.getElementById('h-phone').value,
        licenseNo: document.getElementById('h-license').value,
        latitude: parseFloat(document.getElementById('h-lat').value),
        longitude: parseFloat(document.getElementById('h-lng').value),
      }),
    });
    showMsg(msg, 'Registered! An admin must approve your hospital before you can raise requests. You can log in now.', 'success');
    document.getElementById('login-email').value = document.getElementById('h-email').value;
    showTab('login');
  } catch (err) {
    showMsg(msg, err.message, 'error');
  }
});

// Already logged in - or still holding a valid refresh cookie from an
// earlier session, even in a brand new tab - skip straight to the dashboard.
function goToDashboard(role) {
  if (role === 'DONOR') window.location.href = '/donor.html';
  else if (role === 'HOSPITAL') window.location.href = '/hospital.html';
  else if (role === 'ADMIN') window.location.href = '/admin.html';
}

(async function redirectIfLoggedIn() {
  if (getToken() && getRole()) {
    goToDashboard(getRole());
    return;
  }
  if (await tryRefresh()) {
    goToDashboard(getRole());
  }
})();
