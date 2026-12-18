# Confirmación del registro con Gmail

El servidor de Asadito RG envía una solicitud firmada por HTTPS. Google Apps Script la valida y envía el código desde la cuenta que publicó el script. Para esto se usa MailApp. La contraseña de Gmail nunca se ingresa en Render.

## 1. Preparar la cuenta que envía

1. Iniciá sesión con la cuenta de Gmail de Asadito RG y abrí [un proyecto nuevo](https://script.google.com/home/projects/create).
2. Abrí [Codigo.gs](./Codigo.gs), usá el botón de GitHub para copiar el archivo completo y reemplazá el contenido del editor de Apps Script. Guardá el proyecto como **Asadito RG**.
3. En el selector de funciones elegí **prepararCorreo** y pulsá **Ejecutar**. Autorizá el permiso de envío con la cuenta nueva. Si Google muestra una advertencia, comprobá que el proyecto sea el que acabás de crear y que contenga solamente el código revisado. Esta función consulta la cuota y crea una clave privada sin enviar correos.
4. En el engranaje **Configuración del proyecto → Propiedades de la secuencia de comandos** buscá `ASADITO_GMAIL_SECRET`. Si no aparece, recargá el editor. Copiá su valor de 64 caracteres directamente a Render. Mantené privado el proyecto y no compartas la clave en capturas ni en el chat.

## 2. Publicar como aplicación web

1. En el editor elegí **Implementar → Nueva implementación**. En el engranaje de tipo elegí **Aplicación web**.
2. Seleccioná **Ejecutar como yo** (cuenta de Asadito RG) y **Quién tiene acceso → Cualquier persona**. Debe permitir el acceso sin iniciar sesión porque la solicitud la hace Render. El script solo acepta solicitudes con firma válida y datos de registro recientes. No compartas acceso de edición al proyecto.
3. Pulsá **Implementar** y copiá la **URL de la aplicación web**. Debe empezar con `https://script.google.com/macros/s/` y terminar en `/exec`. La URL de prueba `/dev` requiere autenticación.

## 3. Configurar el servicio existente en Render

En **asadito-rg → Environment → Edit** agregá las dos variables juntas, sin comillas ni espacios adicionales.

| Variable | Valor |
|---|---|
| `ASADITO_GMAIL_URL` | URL completa de la aplicación web publicada |
| `ASADITO_GMAIL_SECRET` | Valor de la propiedad privada generada en Google |

Guardá y desplegá la última versión de `feature/registro-cortes-sucursales`. Si el despliegue automático está desactivado, usá **Manual Deploy → Deploy latest commit**. Conservá las demás variables, la base y el servicio actuales.

Una sola variable de Google activa esta configuración y exige que ambas estén completas. Si hay un error, se evita reenviar el código por otro proveedor. Al retirar ambas, el registro vuelve a utilizar Resend si está configurado. Los avisos opcionales de presupuestos siguen usando Resend y están apagados por defecto.

## 4. Prueba de registro

Cuando Render muestre **Live**, comprobá que [/health](https://asadito-rg.onrender.com/health) responda OK. Abrí [Asadito RG](https://asadito-rg.onrender.com/) y elegí **Ingresar → Creá tu cuenta**. Usá una dirección que controles, distinta de la cuenta de administración y aún sin registrar. Revisá la bandeja de entrada y el spam. Ingresá el código en el mismo navegador antes de que pasen 10 minutos.

| Síntoma | Qué revisar |
|---|---|
| `firma` en los logs de Render | Copiá otra vez la propiedad secreta del proyecto que publicó esa URL. |
| Error de acceso, página de Google o respuesta HTML | Revisá la URL, el acceso anónimo y la cuenta que autorizó el envío. Abrir la URL directamente hace un GET y no prueba el envío por POST. |
| `error` al enviar | Revisá **Ejecuciones** de Apps Script y volvé a ejecutar **prepararCorreo** para verificar los permisos y la cuota. |
| Cuota agotada | Esperá su renovación. Google publica un límite habitual de [100 destinatarios diarios para cuentas personales](https://developers.google.com/apps-script/guides/services/quotas), sujeto a cambios. |

Si modificás el script, usá **Implementar → Administrar implementaciones → Editar → Nueva versión** para mantener la misma URL. Para reemplazar una clave expuesta, eliminá la propiedad, ejecutá de nuevo **prepararCorreo** y actualizá Render.
