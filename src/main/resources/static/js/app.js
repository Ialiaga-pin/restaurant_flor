function csrfToken() {
    return document.querySelector('meta[name="_csrf"]')?.content || '';
}

function h(tag, attrs, ...kids) {
    const node = document.createElement(tag);
    for (const key in (attrs || {})) {
        if (key === 'text') node.textContent = attrs[key];
        else if (key === 'class') node.className = attrs[key];
        else node.setAttribute(key, attrs[key]);
    }
    kids.forEach(child => node.append(child));
    return node;
}

function formPos(action, ...kids) {
    const form = h('form', { 'data-pos': '', action, method: 'post' });
    form.append(h('input', { type: 'hidden', name: '_csrf', value: csrfToken() }));
    kids.forEach(child => form.append(child));
    return form;
}

window.h = h;
window.formPos = formPos;

function mostrarError(msg) {
    let banner = document.querySelector('.banner.error');
    if (!banner) {
        banner = document.createElement('p');
        banner.className = 'banner error';
        banner.setAttribute('role', 'alert');
        document.querySelector('.app-header').after(banner);
    }
    banner.replaceChildren(document.createTextNode(msg));
    const cerrar = document.createElement('button');
    cerrar.type = 'button';
    cerrar.className = 'banner-cerrar';
    cerrar.setAttribute('aria-label', 'Cerrar mensaje de error');
    cerrar.textContent = '×';
    cerrar.addEventListener('click', () => banner.remove());
    banner.append(cerrar);
    banner.hidden = false;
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
        let msg = res.status === 403
            ? 'No se pudo validar la acción. Recarga la página y vuelve a intentarlo.'
            : 'Error inesperado';
        try { msg = (await res.json()).error || msg; } catch (e) { /* respuesta sin JSON */ }
        mostrarError(msg);
        return null;
    }
    try { return await res.json(); } catch (e) { return {}; }
}

function estadoAccion(form) {
    if (form.dataset.pending) return form.dataset.pending;
    const url = new URL(form.action, location.href).pathname;
    if (url.startsWith('/mod/catalogo/') || url.startsWith('/mod/usuarios/')
        || url.startsWith('/mod/inventario/')) return 'Guardando cambios…';
    if (url.endsWith('/finalizar')) return 'Cobrando…';
    if (url.endsWith('/anular')) return 'Anulando…';
    if (url.endsWith('/ocupar')) return 'Abriendo mesa…';
    if (url.includes('/items')) return 'Actualizando orden…';
    if (url.includes('/correo-prueba')) return 'Enviando correo…';
    if (url.endsWith('/ejecutar')) return 'Cerrando el día…';
    if (url.endsWith('/aprobar')) return 'Aplicando precio…';
    if (url.endsWith('/rechazar')) return 'Rechazando solicitud…';
    if (url.includes('/disponible')) return 'Guardando disponibilidad…';
    if (url.includes('/toggle')) return 'Guardando acceso…';
    if (url.includes('/solicitudes')) return 'Enviando solicitud…';
    return 'Procesando…';
}

function estadoGlobal() {
    let region = document.getElementById('pos-estado-global');
    if (!region) {
        region = document.createElement('p');
        region.id = 'pos-estado-global';
        region.className = 'sr-only';
        region.setAttribute('role', 'status');
        region.setAttribute('aria-live', 'polite');
        region.setAttribute('aria-atomic', 'true');
        document.body.append(region);
    }
    return region;
}

document.addEventListener('submit', async event => {
    const form = event.target;
    if (!(form instanceof HTMLFormElement) || !form.matches('form[data-pos]')) return;
    event.preventDefault();
    if (form.dataset.enviando === 'true') return;
    if (form.dataset.confirm && !window.confirm(form.dataset.confirm)) return;
    const body = {};
    new FormData(form).forEach((value, key) => { body[key] = value; });
    const submitters = [...form.querySelectorAll('button[type="submit"], input[type="submit"]')];
    const originalSubmitters = submitters.map(button => ({ button, text: button.textContent, disabled: button.disabled }));
    const mensajePendiente = estadoAccion(form);
    form.dataset.enviando = 'true';
    estadoGlobal().textContent = mensajePendiente;
    submitters.forEach(button => {
        button.disabled = true;
        if (button instanceof HTMLButtonElement) button.textContent = mensajePendiente;
    });
    form.setAttribute('aria-busy', 'true');
    const restaurar = () => {
        form.removeAttribute('aria-busy');
        delete form.dataset.enviando;
        originalSubmitters.forEach(({ button, text, disabled }) => {
            if (!button.isConnected) return;
            button.disabled = disabled;
            if (button instanceof HTMLButtonElement) button.textContent = text;
        });
    };
    try {
        const result = await posAccion(form.action, body);
        if (!result) {
            estadoGlobal().textContent = 'No se completó la acción. Revisa el mensaje de error.';
            restaurar();
            return;
        }
        if (form.dataset.goto === 'orden' && result.ordenId) {
            location.assign('/camarero/ordenes/' + result.ordenId);
            return;
        }
        if (window.posTrasAccion) await window.posTrasAccion(result, form);
        estadoGlobal().textContent = form.dataset.success || 'Acción completada.';
        restaurar();
    } catch (error) {
        mostrarError('Error inesperado');
        estadoGlobal().textContent = 'No se completó la acción. Revisa el mensaje de error.';
        restaurar();
    }
});
