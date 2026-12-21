# Auditoría heurística de usabilidad

## Alcance

Revisión estática de acceso, mesas, órdenes, perfil y paneles MOD de inventario, catálogo, usuarios y cierre. Se revisaron plantillas, JavaScript y controladores con heurísticas de Nielsen, teclado, etiquetas accesibles, estados de carga, errores, diseño móvil y consistencia visual.

Esto no sustituye pruebas con participantes ni una sesión visual automatizada. El entorno no tiene navegador de pruebas; Maven no arrancó desde el wrapper (`Cannot start maven from wrapper`) y Node no está instalado. La pasada funcional con Neon y la prueba en móvil siguen pendientes.

## Cambios aplicados

- Se reemplazaron los emojis de navegación, mesas, acciones, usuarios, cierre y favicon por iconos SVG locales de trazos consistentes.
- Se añadieron un fondo de figuras tenues y animaciones breves para tarjetas, diálogos y cargas, respetando `prefers-reduced-motion`.
- Inventario conserva valores editados cuando llega stock por WebSocket. Orden aplaza el render de líneas si el foco está dentro de la edición activa.
- Mesas, orden e inventario muestran conexión y reconexión. Usuarios conserva la lista si falla el refresco y ofrece reintentar.
- Acceso, perfil, creación y reseteo comparten el visor de contraseña; creación, reseteo y perfil usan los mismos requisitos en pantalla y servidor: ocho caracteres, mayúscula, número y carácter especial.

## Pendientes priorizados

### P1 — Validar la edición concurrente

Las protecciones de inventario y orden se implementaron, pero falta probar con dos sesiones reales: una editando mientras otra cambia stock, orden o precio. Confirmar que no se pierde texto ni se bloquean las acciones posteriores.

### P2 — Confirmar reconexión después de una caída

Los indicadores están en mesas, orden e inventario. Falta comprobar que una desconexión posterior a una conexión exitosa también cambia el indicador y recupera los eventos al reconectar.

### P2 — Revisar densidad móvil

Mesas fuerza tres columnas hasta 600 px y usa etiquetas pequeñas en estados y botones. Probar 320, 360 y 390 px; considerar dos columnas en los anchos más estrechos si cuesta leer o tocar acciones. Mantener objetivos táctiles de 44 px.

### P2 — Anuncios accesibles de cambios

La interfaz comunica la conexión, pero aún falta validar anuncios discretos para cambios importantes de mesa, stock agotado y estado de orden. Evitar anunciar cada actualización del contador de tiempo.

### P3 — Probar recuperación y errores en todas las pantallas

Validar fallos de red, sesión vencida, respuestas 4xx/5xx y listas vacías en inventario, catálogo y usuarios. Conservar lo que se ve cuando falla una recarga, explicar cómo reintentar y evitar mensajes de éxito prematuros.

### P3 — Comprobar contraste y jerarquía visual

Probar móvil, zoom al 200 %, orientación horizontal, teclado y foco visible. Ajustar texto secundario, estados, precios y avisos donde pierdan legibilidad.

## Recorrido de validación

1. Con camarero y MOD: iniciar sesión, cambiar credenciales iniciales, abrir/editar/cobrar/anular órdenes, ajustar stock, administrar catálogo y usuarios, exportar y cerrar el día.
2. Repetir con teclado, lector de pantalla y móvil estrecho. Revisar el foco al abrir/cerrar confirmaciones y durante eventos en vivo.
3. Simular desconexión y reconexión, sesión vencida, errores 4xx/5xx y listas vacías.
4. Hacer pruebas moderadas con camareros y MOD, registrando éxito de tarea, tiempo, errores y comentarios; repriorizar según lo observado.
