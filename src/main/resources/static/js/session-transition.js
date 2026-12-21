(() => {
    const overlay = document.getElementById('session-transition');
    if (!overlay) return;

    function mostrar(tipo) {
        overlay.classList.remove('is-entering', 'is-exiting', 'is-done');
        overlay.classList.add('is-visible', 'is-loading', tipo === 'entrando' ? 'is-entering' : 'is-exiting');
        overlay.setAttribute('aria-hidden', 'false');
    }

    const transicionPendiente = sessionStorage.getItem('pos-session-transition');
    if (transicionPendiente) {
        const [tipoPendiente, marcaTiempo] = transicionPendiente.split(':');
        mostrar(tipoPendiente);
        const reducirMovimiento = matchMedia('(prefers-reduced-motion: reduce)').matches;
        if (tipoPendiente === 'entrando') {
            const inicio = Number(marcaTiempo) || Date.now();
            const ocultarAlCargar = () => {
                const restante = Math.max(0, 2000 - (Date.now() - inicio));
                window.setTimeout(() => finalizarTransicion(), restante);
            };
            if (document.readyState === 'complete') ocultarAlCargar();
            else window.addEventListener('load', ocultarAlCargar, { once: true });
        } else {
            finalizarTransicion(reducirMovimiento ? 120 : 1800);
        }
    }

    function finalizarTransicion(retardo = 0) {
        window.setTimeout(() => {
            sessionStorage.removeItem('pos-session-transition');
            overlay.classList.add('is-done');
            window.setTimeout(() => {
                overlay.classList.remove('is-visible', 'is-entering', 'is-exiting', 'is-loading', 'is-done');
                overlay.setAttribute('aria-hidden', 'true');
            }, 400);
        }, retardo);
    }

    document.addEventListener('submit', event => {
        const form = event.target;
        if (!(form instanceof HTMLFormElement)) return;

        const path = new URL(form.action, location.href).pathname;
        const entering = path === '/login';
        const exiting = path === '/logout';
        if (!entering && !exiting) return;

        if (form.dataset.transitioning === 'true') return;
        form.dataset.transitioning = 'true';
        const tipo = entering ? 'entrando' : 'saliendo';
        mostrar(tipo);
        if (entering) {
            event.preventDefault();
            const inicio = Date.now();
            sessionStorage.setItem('pos-session-transition', `${tipo}:${inicio}`);
            window.setTimeout(() => HTMLFormElement.prototype.submit.call(form), 2000);
            return;
        }

        event.preventDefault();
        const reducirMovimiento = matchMedia('(prefers-reduced-motion: reduce)').matches;
        window.setTimeout(() => HTMLFormElement.prototype.submit.call(form), reducirMovimiento ? 120 : 1800);
    }, true);
})();
