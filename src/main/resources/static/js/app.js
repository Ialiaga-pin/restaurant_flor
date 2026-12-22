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

function actualizarConexionTiempoReal(estado, mensaje) {
    const region = document.getElementById('realtime-status');
    if (!region) return;
    region.dataset.estado = estado;
    region.replaceChildren(posIcon(estado === 'conectado' ? 'check' : 'alert'), document.createTextNode(' ' + mensaje));
}

const ETIQUETAS_REGLAS_CLAVE = {
    longitud: 'al menos 8 caracteres',
    mayuscula: 'una letra mayúscula',
    numero: 'un número',
    especial: 'un carácter especial'
};

function evaluarReglasPassword(input) {
    const valor = input.value;
    const resultado = {
        longitud: [...valor].length >= 8,
        mayuscula: /\p{Lu}/u.test(valor),
        numero: /\p{Nd}/u.test(valor),
        especial: /[^\p{L}\p{Nd}]/u.test(valor)
    };
    const grupo = input.closest('[data-password-group]');
    if (grupo) {
        const cumplidas = Object.values(resultado).filter(Boolean).length;
        const barra = grupo.querySelector('[data-strength-bar]');
        const etiqueta = grupo.querySelector('[data-strength-label]');
        if (barra) {
            barra.style.width = `${cumplidas * 25}%`;
            barra.dataset.nivel = String(cumplidas);
        }
        if (etiqueta) etiqueta.textContent = valor.length === 0 ? 'Escribe una contraseña' :
            cumplidas === 4 ? 'Contraseña segura' : cumplidas >= 3 ? 'Contraseña casi lista' : 'Contraseña débil';
        grupo.querySelectorAll('[data-regla]').forEach(regla => {
            regla.classList.toggle('cumplida', resultado[regla.dataset.regla]);
        });
        const error = grupo.querySelector('[data-strength-error]');
        if (error?.dataset.tipo === 'reglas') error.textContent = '';
    }
    return resultado;
}

window.evaluarReglasPassword = evaluarReglasPassword;
document.addEventListener('input', event => {
    if (event.target instanceof HTMLInputElement && event.target.matches('[data-password-check]')) {
        evaluarReglasPassword(event.target);
    }
});

document.addEventListener('click', event => {
    if (!(event.target instanceof Element)) return;
    const button = event.target.closest('.password-toggle[data-password-target]');
    if (!button) return;
    const input = document.getElementById(button.dataset.passwordTarget);
    if (!input) return;
    const mostrar = input.type === 'password';
    input.type = mostrar ? 'text' : 'password';
    button.setAttribute('aria-pressed', String(mostrar));
    button.setAttribute('aria-label', mostrar ? 'Ocultar contraseña' : 'Mostrar contraseña');
    button.replaceChildren(posIcon(mostrar ? 'eye-off' : 'eye'));
});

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
        return { redirecting: true };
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

function confirmarEnApp(form, mensaje) {
    return new Promise(resolve => {
        const dialog = document.createElement('dialog');
        dialog.className = 'pos-confirm-dialog';
        dialog.setAttribute('aria-labelledby', 'pos-confirm-title');
        dialog.setAttribute('aria-describedby', 'pos-confirm-message');

        const contenido = document.createElement('div');
        contenido.className = 'pos-confirm-content';
        const titulo = document.createElement('h2');
        titulo.id = 'pos-confirm-title';
        titulo.textContent = 'Confirma antes de continuar';
        const descripcion = document.createElement('p');
        descripcion.id = 'pos-confirm-message';
        descripcion.textContent = mensaje;

        const acciones = document.createElement('div');
        acciones.className = 'pos-confirm-actions';
        const volver = document.createElement('button');
        volver.type = 'button';
        volver.className = 'btn-mesa btn-ver';
        volver.textContent = 'Volver';
        const continuar = document.createElement('button');
        continuar.type = 'button';
        continuar.className = 'btn-mesa';
        const submitter = form.querySelector('button[type="submit"], input[type="submit"]');
        continuar.textContent = submitter?.textContent.trim() || submitter?.getAttribute('aria-label') || 'Continuar';
        if (submitter?.classList.contains('btn-anular')) continuar.classList.add('btn-anular');
        else if (submitter?.classList.contains('btn-cobrar')) continuar.classList.add('btn-cobrar');

        acciones.append(volver, continuar);
        contenido.append(titulo, descripcion, acciones);
        dialog.append(contenido);
        document.body.append(dialog);

        const cerrar = confirmado => {
            if (dialog.open) dialog.close(confirmado ? 'confirmar' : 'cancelar');
        };
        volver.addEventListener('click', () => cerrar(false));
        continuar.addEventListener('click', () => cerrar(true));
        dialog.addEventListener('cancel', event => {
            event.preventDefault();
            cerrar(false);
        });
        dialog.addEventListener('close', () => {
            const confirmado = dialog.returnValue === 'confirmar';
            dialog.remove();
            resolve(confirmado);
        }, { once: true });

        dialog.showModal();
        volver.focus();
    });
}

document.addEventListener('submit', async event => {
    const form = event.target;
    if (!(form instanceof HTMLFormElement) || !form.matches('form[data-pos]')) return;
    event.preventDefault();
    if (form.dataset.enviando === 'true') return;
    const claveDebil = [...form.querySelectorAll('[data-password-check]')]
        .find(input => Object.values(evaluarReglasPassword(input)).some(cumplida => !cumplida));
    if (claveDebil) {
        const reglas = evaluarReglasPassword(claveDebil);
        const faltantes = Object.entries(reglas).filter(([, cumple]) => !cumple)
            .map(([regla]) => ETIQUETAS_REGLAS_CLAVE[regla]);
        const error = claveDebil.closest('[data-password-group]')?.querySelector('[data-strength-error]');
        if (error) {
            error.dataset.tipo = 'reglas';
            error.textContent = 'La contraseña debe incluir ' + faltantes.join(', ') + '.';
        }
        claveDebil.focus();
        return;
    }
    if (form.dataset.confirm && !await confirmarEnApp(form, form.dataset.confirm)) return;
    const body = {};
    new FormData(form).forEach((value, key) => { body[key] = value; });
    const submitters = [...form.querySelectorAll('button[type="submit"], input[type="submit"]')];
    const originalSubmitters = submitters.map(button => ({
        button,
        contenido: button instanceof HTMLButtonElement
            ? [...button.childNodes].map(node => node.cloneNode(true))
            : null,
        text: button instanceof HTMLButtonElement ? null : button.value,
        disabled: button.disabled
    }));
    const mensajePendiente = estadoAccion(form);
    const rutaAccion = new URL(form.action, location.href).pathname;
    const accionRapidaOrden = /\/items\/\d+\/(mas|menos)$/.test(rutaAccion);
    form.dataset.enviando = 'true';
    if (!accionRapidaOrden) estadoGlobal().textContent = mensajePendiente;
    submitters.forEach(button => {
        button.disabled = true;
        if (!accionRapidaOrden && button instanceof HTMLButtonElement) button.textContent = mensajePendiente;
    });
    form.setAttribute('aria-busy', 'true');
    const restaurar = () => {
        form.removeAttribute('aria-busy');
        delete form.dataset.enviando;
        originalSubmitters.forEach(({ button, contenido, text, disabled }) => {
            if (!button.isConnected) return;
            button.disabled = disabled;
            if (button instanceof HTMLButtonElement) button.replaceChildren(...contenido);
            else button.value = text;
        });
    };
    try {
        const result = await posAccion(form.action, body);
        if (result?.redirecting) return;
        if (!result) {
            estadoGlobal().textContent = 'No se completó la acción. Revisa el mensaje de error.';
            restaurar();
            return;
        }
        if (form.dataset.goto === 'orden' && result.ordenId) {
            location.assign('/camarero/ordenes/' + result.ordenId);
            return;
        }
        const actualizado = window.posTrasAccion ? await window.posTrasAccion(result, form) : true;
        if (actualizado === false) {
            estadoGlobal().textContent = 'Acción realizada, pero no se pudo actualizar la vista.';
            restaurar();
            return;
        }
        estadoGlobal().textContent = form.dataset.success || 'Acción completada.';
        restaurar();
    } catch (error) {
        mostrarError('Error inesperado');
        estadoGlobal().textContent = 'No se completó la acción. Revisa el mensaje de error.';
        restaurar();
    }
});
