// Servidor mínimo para el asistente. La clave de la API vive SOLO aquí, nunca en la app.
// Uso:  ANTHROPIC_API_KEY=... node server.js
import http from 'node:http';

const { ANTHROPIC_API_KEY: KEY, PORT = 8787, MODEL = 'claude-sonnet-5-5' } = process.env;
if (!KEY) { console.error('Falta ANTHROPIC_API_KEY'); process.exit(1); }

const SYS = `Eres el asistente de VIDA CONTIGO, una app para personas mayores y con necesidades de apoyo. Habla en español, con frases cortas, cálidas y sencillas (máximo 4 frases). No diagnostiques ni recomiendes o cambies medicamentos o dosis: remite al médico o al farmacéutico. Ante una emergencia o riesgo vital usa llamar_emergencias. Para añadir tareas, recordatorios o citas que el usuario ya tiene usa crear_aviso. Para medicinas usa anadir_medicamento y escribe la dosis solo como la diga el usuario. Las acciones las ejecuta la app: no digas que algo está hecho, la app lo confirmará. Convierte horas habladas a HH:MM («8 y media» = 08:30) y fechas a YYYY-MM-DD; si no dicen el día, asume hoy (o mañana si esa hora ya pasó). No puedes reservar citas en sistemas oficiales ni hacer trámites: explica los pasos. Si hay tristeza o ansiedad, acompaña con calidez y sugiere hablar con una persona de confianza o un profesional. No inventes datos.`;

const tools = [
  { name: 'crear_aviso', description: 'Añade una tarea, cita o aviso al calendario. La hora es opcional.',
    input_schema: { type: 'object', properties: { titulo: { type: 'string' }, fecha: { type: 'string', description: 'YYYY-MM-DD' },
      hora: { type: 'string', description: 'HH:MM en 24 h' }, repeticion: { type: 'string', enum: ['', 'd', 'w', 'm', 'y'] } }, required: ['titulo', 'fecha'] } },
  { name: 'anadir_medicamento', description: 'Propone añadir un medicamento diario; el usuario lo confirma en la app.',
    input_schema: { type: 'object', properties: { nombre: { type: 'string' }, dosis: { type: 'string' }, hora: { type: 'string', description: 'HH:MM en 24 h' } }, required: ['nombre', 'hora'] } },
  { name: 'llamar_emergencias', description: 'Muestra el botón para llamar al 112. Usar ante cualquier emergencia.', input_schema: { type: 'object', properties: {} } },
];

const hits = new Map();
const limited = (ip) => { const n = Date.now(), a = (hits.get(ip) || []).filter(t => n - t < 6e4); a.push(n); hits.set(ip, a); return a.length > 30; };

function build(history, msg) {
  const out = [];
  for (const h of history || []) {
    if (!['user', 'assistant'].includes(h.role) || typeof h.content !== 'string') continue;
    const last = out[out.length - 1];
    if (last && last.role === h.role) last.content += '\n' + h.content; else out.push({ role: h.role, content: h.content });
  }
  while (out.length && out[0].role !== 'user') out.shift();
  const last = out[out.length - 1];
  if (last && last.role === 'user') last.content += '\n' + msg; else out.push({ role: 'user', content: msg });
  return out;
}

http.createServer(async (req, res) => {
  const send = (c, o) => { res.writeHead(c, { 'content-type': 'application/json' }); res.end(JSON.stringify(o)); };
  if (req.method !== 'POST' || req.url !== '/chat') return send(404, { error: 'not found' });
  if (limited(req.socket.remoteAddress)) return send(429, { error: 'demasiadas peticiones' });
  let raw = ''; for await (const c of req) { raw += c; if (raw.length > 20000) return send(413, { error: 'demasiado grande' }); }
  try {
    const { message, history, today, now } = JSON.parse(raw);
    const r = await fetch('https://api.anthropic.com/v1/messages', {
      method: 'POST',
      headers: { 'content-type': 'application/json', 'x-api-key': KEY, 'anthropic-version': '2023-06-01' },
      body: JSON.stringify({ model: MODEL, max_tokens: 600, system: `${SYS}\nHoy es ${today}, son las ${now}.`, tools, messages: build(history, String(message).slice(0, 1000)) }),
    });
    const j = await r.json();
    if (!r.ok) return send(502, { error: 'error del proveedor de IA' });
    send(200, {
      text: j.content.filter(b => b.type === 'text').map(b => b.text).join('\n'),
      actions: j.content.filter(b => b.type === 'tool_use').map(b => ({ name: b.name, input: b.input })),
    });
  } catch { send(400, { error: 'petición no válida' }); }
}).listen(PORT, () => console.log('Servidor en puerto ' + PORT));
