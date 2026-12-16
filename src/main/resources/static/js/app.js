function mostrarError(msg) {
    let banner = document.querySelector('.banner.error');
    if (!banner) {
        banner = document.createElement('p');
        banner.className = 'banner error';
        document.querySelector('.app-header').after(banner);
    }
    banner.textContent = msg;
    banner.hidden = false;
    clearTimeout(banner._t);
    banner._t = setTimeout(() => { banner.hidden = true; }, 4000);
}

async function posAccion(url, body) {
    const token = document.querySelector('meta[name="_csrf"]').content;
    const header = document.querySelector('meta[name="_csrf_header"]').content;
    const res = await fetch(url, {
        method: 'POST',
        credentials: 'same-origin',
        headers: { [header]: token, 'Content-Type': 'application/x-www-form-urlencoded' },
        body: new URLSearchParams(body || {})
    });
    if (!res.ok) {
        let msg = 'Error inesperado';
        try { msg = (await res.json()).error || msg; } catch (e) { /* respuesta vacía/no JSON */ }
        mostrarError(msg);
        return false;
    }
    return true;
}

document.addEventListener('submit', async (e) => {
    const form = e.target;
    if (!(form instanceof HTMLFormElement) || !form.matches('form[data-pos]')) return;
    e.preventDefault();
    const body = {};
    new FormData(form).forEach((value, key) => { body[key] = value; });
    try {
        await posAccion(form.action, body);
    } catch (error) {
        mostrarError('Error inesperado');
    }
});
