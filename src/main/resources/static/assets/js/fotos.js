import { escape } from "./session.js";

const cortes = ["tapa de asado", "vacio", "asado", "molleja", "matambre",
  "salchicha parrillera", "chorizo bombon de carne", "chinchulin"];

export function foto(corte) {
  if (corte.fotoUrl?.startsWith("https://"))
    return `<img class="foto-corte" src="${escape(corte.fotoUrl)}" loading="lazy" alt="" referrerpolicy="no-referrer">`;
  const nombre = corte.nombre.normalize("NFD").replace(/[\u0300-\u036f]/g, "")
    .toLowerCase().replace(/\s+x\s*kg\.?$/, "").trim();
  const n = cortes.indexOf(nombre);
  if (n < 0) return "";
  return `<span class="foto-corte" aria-hidden="true" style="background-position:${n % 2 * 100}% ${Math.floor(n / 2) * 100 / 3}%"></span>`;
}
