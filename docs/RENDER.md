# Asadito RG en Render

1. En [Render](https://dashboard.render.com/) elegí **New → Blueprint** y conectá el repositorio foxmcloud/AsaditoRgv2. Elegí la rama `feature/render-correo-estadisticas` y el archivo `render.yaml` de la raíz.
2. Ingresá `ASADITO_ADMIN_EMAIL` y `ASADITO_ADMIN_PASSWORD` sin comillas. Usá una clave única de 10 caracteres como mínimo y 72 bytes como máximo. Se usan para crear la cuenta en el primer arranque. Cambiar esa variable después no cambia la clave guardada.
3. Revisá los planes antes de confirmar. El Blueprint solicita un servicio Docker y PostgreSQL gratuitos. La base gratuita de Render vence a los 30 días. Respaldá los datos o migrá antes del vencimiento. El servicio web puede suspenderse por inactividad y perder sesiones al reiniciar.
4. Cuando esté activo, abrí la URL HTTPS del servicio y comprobá que `/health` devuelva OK. La base nueva incluye cortes y comercios. No migra datos de tu PC. En `/gestion.html` ingresá como administrador, creá un operador e iniciá sesión con ese operador para publicar precios.

## Avisos opcionales

En **Environment** del servicio web agregá `RESEND_API_KEY` (clave de envío de Resend) y `ASADITO_MAIL_FROM` (dirección de un dominio verificado en Resend). Guardá y redesplegá. No pongas claves en Git ni en el frontend.

Cada presupuesto confirmado genera un aviso por HTTPS al correo de la cuenta. Si falta alguna variable el envío se omite. Si falla, el presupuesto sigue guardado y se registra el error sin el destinatario ni la clave. No hay reintentos persistentes. Para una demostración usá una cuenta propia. El registro actual no verifica la titularidad del correo, por lo que conviene verificar direcciones y limitar envíos antes de abrirlo al público general.

## Prueba funcional

Con una cuenta de cliente, guardá dos presupuestos de importes diferentes. Revisá los avisos en tu bandeja y en el panel de Resend. En **Mis presupuestos → Mis estadísticas** comprobá el promedio, los extremos y la cantidad de nombres de comercios distintos. Buscá un comercio para restringir los cálculos a las filas visibles. Las cifras son estimaciones en ARS, no compras confirmadas.
