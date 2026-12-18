import test from "node:test";
import assert from "node:assert/strict";
import { createHmac, randomUUID } from "node:crypto";
import { readFileSync } from "node:fs";
import { runInNewContext } from "node:vm";

function simulador(cuota = 100) {
  const propiedades = new Map(), cache = new Map(), enviados = [];
  const global = {
    console: { log() {} },
    PropertiesService: { getScriptProperties: () => ({
      getProperty: k => propiedades.get(k), setProperty: (k,v) => propiedades.set(k,v)
    }) },
    LockService: { getScriptLock: () => ({ waitLock() {}, releaseLock() {} }) },
    CacheService: { getScriptCache: () => ({ get: k => cache.get(k), put: (k,v) => cache.set(k,v) }) },
    ContentService: { MimeType:{JSON:"json"}, createTextOutput: raw => ({setMimeType: () => JSON.parse(raw)}) },
    MailApp: { getRemainingDailyQuota: () => cuota, sendEmail: m => enviados.push(m) },
    Utilities: {
      getUuid: randomUUID, Charset:{UTF_8:"utf8"},
      computeHmacSha256Signature: (datos,clave) => createHmac("sha256",clave).update(datos).digest(),
      base64Encode: b => b.toString("base64"), base64Decode: b => Buffer.from(b,"base64"),
      newBlob: b => b,
    },
  };
  runInNewContext(readFileSync(new URL("../../../google-apps-script/Codigo.gs",import.meta.url),"utf8"), global);
  global.prepararCorreo();
  const clave = propiedades.get("ASADITO_GMAIL_SECRET");
  global.prepararCorreo();
  assert.equal(clave, propiedades.get("ASADITO_GMAIL_SECRET"));
  assert.match(clave, /^[a-f0-9]{64}$/);
  function solicitud(cambios = {}) {
    const datos = JSON.stringify({id:randomUUID(), fecha:Date.now(), email:"persona@example.com",
      codigo:"01234567", logo:"aW1n", ...cambios});
    const firma = createHmac("sha256",clave).update(datos).digest("base64");
    return {postData:{contents:JSON.stringify({datos,firma})}};
  }
  return {enviados, solicitud, ejecutar: e => global.doPost(e).estado};
}

test("Apps Script acepta una sola vez la solicitud y conserva los ceros iniciales", () => {
  const {enviados, solicitud, ejecutar} = simulador();
  const e = solicitud();
  assert.equal(ejecutar(e),"enviado");
  assert.equal(ejecutar(e),"repetido");
  assert.equal(enviados.length,1);
  assert.equal(enviados[0].to,"persona@example.com");
  assert.match(enviados[0].htmlBody,/01234567/);
  assert.match(enviados[0].body,/01234567/);
});
test("Apps Script descarta manipulación, solicitudes vencidas y destinatarios múltiples", () => {
  const {enviados, solicitud, ejecutar} = simulador();
  const e = solicitud();
  e.postData.contents = e.postData.contents.replace("persona@", "otro@");
  assert.equal(ejecutar(e),"firma");
  assert.equal(ejecutar(solicitud({fecha:Date.now()-180000})),"invalido");
  assert.equal(ejecutar(solicitud({email:"a@example.com,b@example.com"})),"invalido");
  assert.equal(ejecutar(solicitud({codigo:"<script>"})),"invalido");
  assert.equal(enviados.length,0);
});
test("Apps Script avisa si se agotó la cuota de Gmail", () => {
  const {enviados, solicitud, ejecutar} = simulador(0);
  assert.equal(ejecutar(solicitud()),"cuota");
  assert.equal(enviados.length,0);
});
