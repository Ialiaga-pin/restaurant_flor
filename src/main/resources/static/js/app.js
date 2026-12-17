function mostrarError(msg) {
    let banner = document.querySelector('.banner.error');
    if (!banner) {
        banner = document.createElement('p');
        banner.className = 'banner error';
        banner.setAttribute('role', 'alert');
        document.querySelector('.app-header').after(banner);
    }
    banner.textContent = msg;
    banner.hidden = false;
    clearTimeout(banner._t);
    banner._t = setTimeout(() => { banner.hidden = true; }, 4000);
}

async function posAccion(url, body) {
    const token = document.querySelector('meta[name="_csrf"]')?.content;
    const header = document.querySelector('meta[name="_csrf_header"]')?.content;
    const res = await fetch(url, {
        method: 'POST',
        credentials: 'same-origin',
        headers: { [header]: token, 'Content-Type': 'application/x-www-form-urlencoded' },
        body: new URLSearchParams(body || {})
    });
    if (res.redirected && new URL(res.url).pathname === '/login') {
        location.assign(res.url);
        return null;
    }
    if (!res.ok) {
        let msg = 'Error inesperado';
        try { msg = (await res.json()).error || msg; } catch (e) { /* respuesta sin JSON */ }
        mostrarError(msg);
        return null;
    }
    try { return await res.json(); } catch (e) { return {}; }
}

document.addEventListener('submit', async event => {
    const form = event.target;
    if (!(form instanceof HTMLFormElement) || !form.matches('form[data-pos]')) return;
    event.preventDefault();
    if (form.dataset.confirm && !window.confirm(form.dataset.confirm)) return;
    const body = {};
    new FormData(form).forEach((value, key) => { body[key] = value; });
    try {
        const result = await posAccion(form.action, body);
        if (!result) return;
        if (form.dataset.goto === 'orden' && result.ordenId) {
            location.assign('/camarero/ordenes/' + result.ordenId);
            return;
        }
        if (window.posTrasAccion) window.posTrasAccion(result, form);
    } catch (error) {
        mostrarError('Error inesperado');
    }
});
