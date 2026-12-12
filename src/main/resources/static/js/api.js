// Thin fetch wrapper: attaches the JWT, centralizes error handling.
// The token lives in sessionStorage only for this phase - Phase 7 moves to
// an HttpOnly refresh-token cookie, which this helper will then stop needing.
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

function logout() {
  clearSession();
  window.location.href = '/index.html';
}

// Call at the top of every protected page. Redirects home if not logged in
// as the expected role, so a donor can't just type /admin.html in the bar.
function requireRole(expectedRole) {
  if (!getToken() || getRole() !== expectedRole) {
    window.location.href = '/index.html';
    throw new Error('redirecting');
  }
}

async function apiFetch(path, options = {}) {
  const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
  const token = getToken();
  if (token) headers['Authorization'] = 'Bearer ' + token;

  const res = await fetch(API_BASE + path, Object.assign({}, options, { headers }));

  if (res.status === 401) {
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
