// Thin fetch wrapper: attaches the JWT, centralizes error handling, and
// transparently uses the HttpOnly refresh-token cookie to mint a new access
// token when the current one has expired - the access token itself still
// lives only in sessionStorage (cleared when the tab closes), never in a
// cookie, so it's never sent anywhere automatically.
const API_BASE = '/api/v1';

function getToken() {
  return sessionStorage.getItem('lifelink.token');
}

function getRole() {
  return sessionStorage.getItem('lifelink.role');
}

function setSession(token, role) {
  sessionStorage.setItem('lifelink.token', token);
  sessionStorage.setItem('lifelink.role', role);
}

function clearSession() {
  sessionStorage.removeItem('lifelink.token');
  sessionStorage.removeItem('lifelink.role');
}

function getCookie(name) {
  const match = document.cookie.match('(?:^|; )' + name + '=([^;]*)');
  return match ? decodeURIComponent(match[1]) : null;
}

// The refresh/logout endpoints are authenticated by an HttpOnly cookie the
// browser attaches automatically, so a malicious *other* site could trigger
// them blindly - this header is the double-submit half of that defense: a
// cross-site page can't read our csrfToken cookie, so it can't reproduce it.
function csrfHeaders() {
  const csrf = getCookie('csrfToken');
  return csrf ? { 'X-CSRF-Token': csrf } : {};
}

async function tryRefresh() {
  try {
    const res = await fetch(API_BASE + '/auth/refresh', {
      method: 'POST',
      headers: csrfHeaders(),
    });
    if (!res.ok) return false;
    const body = await res.json();
    setSession(body.accessToken, body.role);
    return true;
  } catch (e) {
    return false;
  }
}

async function logout() {
  try {
    await fetch(API_BASE + '/auth/logout', { method: 'POST', headers: csrfHeaders() });
  } catch (e) {
    // Best-effort server-side revocation - the client-side session clears regardless.
  }
  clearSession();
  window.location.href = '/index.html';
}

// Call at the top of every protected page's init. If there's no access
// token in this tab (a fresh tab, or the browser restarted) but the refresh
// cookie is still valid, this silently restores the session instead of
// bouncing the user back to the login form.
async function ensureSession(expectedRole) {
  if (getToken() && getRole() === expectedRole) {
    return true;
  }
  const refreshed = await tryRefresh();
  if (refreshed && getRole() === expectedRole) {
    return true;
  }
  clearSession();
  window.location.href = '/index.html';
  return false;
}

async function apiFetch(path, options = {}, _isRetry = false) {
  const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
  const token = getToken();
  if (token) headers['Authorization'] = 'Bearer ' + token;

  const res = await fetch(API_BASE + path, Object.assign({}, options, { headers }));

  if (res.status === 401 && !_isRetry && path !== '/auth/refresh') {
    const refreshed = await tryRefresh();
    if (refreshed) {
      return apiFetch(path, options, true);
    }
    clearSession();
    window.location.href = '/index.html';
    throw new Error('Session expired');
  }

  const text = await res.text();
  let body = null;
  if (text) {
    try { body = JSON.parse(text); } catch (e) { body = text; }
  }

  if (!res.ok) {
    const message = (body && body.message) ? body.message : ('Request failed (' + res.status + ')');
    throw new Error(message);
  }
  return body;
}

// Builds DOM nodes for dynamic content instead of innerHTML, so nothing a
// donor or hospital typed into a name/notes/address field can ever be
// interpreted as markup.
function el(tag, attrs, children) {
  const node = document.createElement(tag);
  if (attrs) {
    for (const [key, value] of Object.entries(attrs)) {
      if (key === 'class') node.className = value;
      else if (key === 'text') node.textContent = value;
      else node.setAttribute(key, value);
    }
  }
  (children || []).forEach(child => {
    if (child) node.appendChild(child);
  });
  return node;
}

function showMsg(container, text, kind) {
  container.textContent = '';
  if (!text) return;
  const node = el('div', { class: 'msg ' + (kind || '') , text });
  container.appendChild(node);
}

function formatDate(iso) {
  if (!iso) return '-';
  const date = new Date(iso);
  return date.toLocaleString();
}
