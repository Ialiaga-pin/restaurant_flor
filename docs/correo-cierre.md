# Correo de cierre

El cierre diario envía el resumen y adjunta el CSV usando la API transaccional de Brevo por HTTPS. El envío se realiza después de guardar el cierre y un fallo de correo no revierte ni bloquea el cierre. En el panel MOD → Cierre, **Enviar correo de prueba** envía el resumen y el CSV actual sin cerrar el día ni modificar órdenes.

## Variables para Brevo API

Configura estas variables en el entorno que ejecuta la aplicación:

| Variable | Uso |
| --- | --- |
| `BREVO_API_KEY` | Clave API de Brevo. |
| `MAIL_FROM` | Dirección remitente verificada en Brevo. |
| `MAIL_DESTINO` | Dirección que recibirá resumen y CSV. |

No guardes las claves en el repositorio ni las compartas en mensajes. En Render agrégalas como variables de entorno y vuelve a desplegar el servicio.

## SMTP conservado para posible actualización

`MAIL_HOST`, `MAIL_PORT`, `MAIL_USER` y `MAIL_PASS` pueden permanecer configuradas, pero la aplicación ya no las usa para enviar el cierre. El sistema de Gmail mediante SMTP no es utilizable ahora en Render Free; se conserva para una posible mejora o actualización de plan. Render Free bloquea SMTP saliente por los puertos 465 y 587; Brevo API usa HTTPS.

## Probar

Después del despliegue, en **MOD → Cierre**, pulsa **Enviar correo de prueba**. Debe llegar un correo con asunto `[PRUEBA] Cierre de día ...` y el CSV adjunto. Esta prueba no cierra el día ni modifica las órdenes.

La API de Brevo recibe el adjunto como contenido Base64 en `POST /v3/smtp/email`. [Referencia de envío transaccional de Brevo](https://developers.brevo.com/reference/send-transac-email). [Límites SMTP de Render](https://render.com/docs/outbound-connections).
