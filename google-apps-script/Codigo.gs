// Ejecutá prepararCorreo una vez, desde el editor y con la cuenta remitente.
function prepararCorreo() {
  const props = PropertiesService.getScriptProperties();
  if (!props.getProperty('ASADITO_GMAIL_SECRET')) {
    props.setProperty('ASADITO_GMAIL_SECRET',
      (Utilities.getUuid() + Utilities.getUuid()).replace(/-/g, ''));
  }
  console.log('Destinatarios disponibles hoy: ' + MailApp.getRemainingDailyQuota());
}

function respuesta_(estado) {
  return ContentService.createTextOutput(JSON.stringify({estado: estado}))
    .setMimeType(ContentService.MimeType.JSON);
}

function firmaValida_(datos, firma, clave) {
  if (typeof firma !== 'string' || firma.length !== 44) return false;
  const esperada = Utilities.base64Encode(
    Utilities.computeHmacSha256Signature(datos, clave, Utilities.Charset.UTF_8));
  let diferencia = 0;
  for (let i = 0; i < esperada.length; i++) {
    diferencia |= esperada.charCodeAt(i) ^ firma.charCodeAt(i);
  }
  return diferencia === 0;
}

function reservar_(id) {
  const lock = LockService.getScriptLock();
  lock.waitLock(4000);
  try {
    const cache = CacheService.getScriptCache();
    if (cache.get(id)) return false;
    cache.put(id, 'usado', 300);
    return true;
  } finally {
    lock.releaseLock();
  }
}

function doPost(e) {
  try {
    if (!e || !e.postData || e.postData.contents.length > 120000) return respuesta_('invalido');
    const solicitud = JSON.parse(e.postData.contents);
    const clave = PropertiesService.getScriptProperties().getProperty('ASADITO_GMAIL_SECRET');
    if (!clave || typeof solicitud.datos !== 'string' ||
        !firmaValida_(solicitud.datos, solicitud.firma, clave)) return respuesta_('firma');
    const p = JSON.parse(solicitud.datos);
    if (typeof p.email !== 'string' || p.email.length > 120 ||
        !/^[a-z0-9._%+'-]+@[a-z0-9.-]+[.][a-z]{2,}$/.test(p.email) ||
        typeof p.codigo !== 'string' || !/^[0-9]{8}$/.test(p.codigo) ||
        !/^[a-f0-9-]{36}$/.test(p.id) || !Number.isSafeInteger(p.fecha) ||
        Math.abs(Date.now() - p.fecha) > 120000) return respuesta_('invalido');
    if (!reservar_(p.id)) return respuesta_('repetido');
    if (MailApp.getRemainingDailyQuota() < 1) return respuesta_('cuota');

    const logo = Utilities.newBlob(Utilities.base64Decode(p.logo), 'image/png', 'asadito.png');
    MailApp.sendEmail({
      to: p.email,
      name: 'Asadito RG',
      subject: 'Confirmá tu correo en Asadito RG',
      body: 'Tu código de registro es ' + p.codigo + '. Vence en 10 minutos. ' +
        'Ingresalo en el mismo navegador donde lo pediste. No lo compartas. ' +
        'Si no pediste el código, ignorá este correo.',
      inlineImages: {logo: logo},
      htmlBody: '<div style="font:16px/1.5 Arial,sans-serif;color:#24392d;max-width:480px;margin:auto;padding:24px">' +
        '<img src="cid:logo" width="150" alt="Asadito RG">' +
        '<h2>Confirmá tu correo</h2><p>Ingresá este código en el navegador donde comenzaste el registro.</p>' +
        '<p style="font:bold 28px monospace;letter-spacing:3px;text-align:center;background:#f7efe5;color:#973820;padding:16px;border-radius:12px">' +
        p.codigo + '</p><p>Vence en <strong>10 minutos</strong>. No lo compartas con nadie.</p>' +
        '<p style="font-size:13px;color:#616b64">Si no pediste este código, podés ignorar el mensaje.</p></div>'
    });
    return respuesta_('enviado');
  } catch (error) {
    return respuesta_('error');
  }
}
