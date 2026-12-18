# Asadito RG en Render

1. En [Render](https://dashboard.render.com/) elegí **New → Blueprint** y conectá el repositorio foxmcloud/AsaditoRgv2. Elegí la rama `feature/registro-cortes-sucursales` y el archivo `render.yaml` de la raíz.
2. Ingresá `ASADITO_ADMIN_EMAIL` y `ASADITO_ADMIN_PASSWORD` sin comillas. Usá una clave única de 10 caracteres como mínimo y 72 bytes como máximo. Se usan para crear la cuenta en el primer arranque. Cambiar esa variable después no cambia la clave guardada.
3. Revisá los planes antes de confirmar. El Blueprint solicita un servicio Docker y PostgreSQL gratuitos. La base gratuita de Render vence a los 30 días. Respaldá los datos o migrá antes del vencimiento. El servicio web puede suspenderse por inactividad y perder sesiones al reiniciar.
4. Cuando esté activo, abrí la URL HTTPS del servicio y comprobá que `/health` devuelva OK. La base nueva incluye cortes y comercios. No migra datos de tu PC. En `/gestion.html` ingresá como administrador, creá un operador e iniciá sesión con ese operador para publicar precios.

## Confirmación de correo antes de publicar esta versión

Para enviar códigos desde Gmail seguí la [guía de Google Apps Script](../google-apps-script/README.md). Cuando configurás Google, tiene prioridad sobre Resend para el registro.

### Alternativa con Resend

En **Environment** del servicio web agregá `RESEND_API_KEY` (clave de envío de Resend) y `ASADITO_MAIL_FROM` (dirección de un dominio verificado en Resend). Guardá y redesplegá. No pongas claves en Git ni en el frontend. Si ya tenés la versión anterior desplegada, configurá estas variables antes de cambiar de rama en el servicio existente. Conservá la base actual.

Sin credenciales no se permiten nuevos registros públicos. Siguen funcionando las cuentas existentes, el administrador y la creación de operadores. El remitente de prueba `onboarding@resend.dev` solo permite enviar al correo de tu cuenta de Resend. Si ya usás esa dirección como administrador, necesitás un dominio verificado para probar el registro con otra dirección.

En **Ingresar → Creá tu cuenta**, pedí un código. En el mismo navegador, ingresá los 8 dígitos y elegí una contraseña de al menos 10 caracteres. El código dura 10 minutos y admite cinco intentos. Podés pedir otro después de un minuto. La cuenta se crea al verificar el código. La sesión y los límites de envío se mantienen en memoria en la instancia, por lo que tras un reinicio hay que solicitar otro código.

Los avisos de presupuestos quedan desactivados por defecto. Para activarlos, configurá Resend y agregá `ASADITO_AVISOS_PRESUPUESTOS=true`.

## Locales y sucursales

Al iniciar, la aplicación crea una sucursal principal por cada local existente y vincula los precios y presupuestos previos que no tienen sucursal. Conserva las direcciones e importes históricos. Respaldá la base antes de la primera actualización.

- En **Locales** creá el negocio con su dirección principal o editá su sede principal. La baja lógica del local oculta todas sus sucursales.
- En **Sucursales** elegí el negocio y cargá el nombre de la sede, el domicilio, la latitud y la longitud. Un mismo negocio admite varias direcciones. La baja de una sede adicional conserva sus presupuestos históricos.
- Como operador publicá precios separados para cada sucursal. Compará el mismo corte en dos sedes y comprobá que el presupuesto muestre el domicilio elegido.

## Fotos

El catálogo incluye imágenes ilustrativas generadas para los ocho cortes iniciales. En **Cortes** podés asignar una URL HTTPS directa a una foto propia. Si la dejás vacía se usa la imagen incluida cuando el nombre coincide con uno de los cortes iniciales.
