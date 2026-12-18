# Correo de cierre

El cierre diario envía el resumen y adjunta el CSV después de guardar el cierre. El envío no revierte ni bloquea el cierre si SMTP falla. El panel MOD también tiene **Enviar correo de prueba**: manda el resumen y CSV actual sin cerrar el día ni modificar órdenes. Para activar el correo se necesitan estas variables de entorno:

| Variable | Uso |
| --- | --- |
| `MAIL_HOST` | Servidor SMTP del proveedor |
| `MAIL_PORT` | Puerto SMTP con STARTTLS, normalmente `587` |
| `MAIL_USER` | Usuario SMTP; en Brevo es el login SMTP, no la clave API |
| `MAIL_PASS` | Contraseña de aplicación de Gmail o clave SMTP de Brevo |
| `MAIL_DESTINO` | Dirección que recibirá el resumen |

STARTTLS, autenticación SMTP y tiempos límite se configuran por defecto. Se pueden cambiar con `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS`, `MAIL_SMTP_STARTTLS_REQUIRED`, `MAIL_SMTP_CONNECTION_TIMEOUT`, `MAIL_SMTP_TIMEOUT` y `MAIL_SMTP_WRITE_TIMEOUT`.

## Gmail

Configura `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_USER` con la cuenta remitente y `MAIL_PASS` con una contraseña de aplicación de Google. La contraseña normal de Gmail no sirve para SMTP con este método.

## Brevo

Configura `MAIL_HOST=smtp-relay.brevo.com`, `MAIL_PORT=587`, `MAIL_USER` con el login SMTP que muestra Brevo y `MAIL_PASS` con la clave SMTP generada en Brevo. La clave API no sustituye a la clave SMTP.

No guardes credenciales en el repositorio ni las envíes en mensajes. Configúralas en el entorno donde se inicia la aplicación. En PowerShell, para la sesión actual:

```powershell
$env:MAIL_HOST = "smtp.gmail.com"
$env:MAIL_PORT = "587"
$env:MAIL_USER = "tu-cuenta-remitente"
$env:MAIL_PASS = "tu-contraseña-de-aplicación"
$env:MAIL_DESTINO = "destino-del-cierre"
```

Para Brevo, usa sus valores SMTP en `MAIL_HOST`, `MAIL_USER` y `MAIL_PASS`. Luego inicia la aplicación desde esa misma sesión.

## Probar el envío

Las variables deben estar definidas en el mismo entorno que inicia la JVM. Si las agregaste después de iniciar la aplicación, reiníciala para que Spring las lea. En el panel **MOD → Cierre**, usa **Enviar correo de prueba**: se envía el resumen y el archivo CSV del día a `MAIL_DESTINO`, sin cerrar el día ni borrar órdenes. El asunto comienza con `[PRUEBA]`.

El proyecto no incluye ni necesita guardar las credenciales. `MAIL_PASS` debe contener la contraseña de aplicación de Gmail (no la contraseña normal de la cuenta); Google requiere que la Verificación en dos pasos esté activada para crear una contraseña de aplicación. Para Gmail se usa el host SMTP `smtp.gmail.com` y puerto `587` con STARTTLS. Para Brevo se usa `smtp-relay.brevo.com`, el login SMTP y una clave SMTP, no la clave API.
