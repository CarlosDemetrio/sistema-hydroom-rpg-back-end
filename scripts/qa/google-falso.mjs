// Provedor OAuth2 falso, SOMENTE para teste local: substitui o Google no login.
// A tela de autorizacao lista usuarios de teste; ?login=<chave> pula a escolha.
import { createServer } from 'node:http';
import { randomUUID } from 'node:crypto';

const PORTA = Number(process.env.PORTA ?? 8099);
const USUARIOS = {
  mestre: { sub: 'qa-mestre', email: 'mestre@qa.local.test', name: 'Mestre QA' },
  jogador: { sub: 'qa-jogador', email: 'jogador@qa.local.test', name: 'Jogador QA' },
  jogador2: { sub: 'qa-jogador2', email: 'jogador2@qa.local.test', name: 'Segundo Jogador QA' },
  admin: { sub: 'qa-admin', email: 'admin@qa.local.test', name: 'Admin QA' },
};
const sessoes = new Map();
const json = (res, corpo, status = 200) => {
  res.writeHead(status, { 'Content-Type': 'application/json' });
  res.end(JSON.stringify(corpo));
};

createServer(async (req, res) => {
  const url = new URL(req.url, `http://localhost:${PORTA}`);
  if (url.pathname === '/auth') {
    const chave = url.searchParams.get('login');
    if (!USUARIOS[chave]) {
      const links = Object.entries(USUARIOS).map(([k, u]) => {
        const alvo = new URL(url);
        alvo.searchParams.set('login', k);
        return `<p><a href="${alvo.search.replaceAll('&', '&amp;')}">${u.name}</a></p>`;
      });
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
      return res.end(`<h1>Login de teste</h1>${links.join('')}`);
    }
    const codigo = randomUUID();
    sessoes.set(codigo, USUARIOS[chave]);
    const volta = new URL(url.searchParams.get('redirect_uri'));
    volta.searchParams.set('code', codigo);
    volta.searchParams.set('state', url.searchParams.get('state') ?? '');
    res.writeHead(302, { Location: volta.toString() });
    return res.end();
  }
  if (url.pathname === '/token') {
    let corpo = '';
    for await (const parte of req) corpo += parte;
    const usuario = sessoes.get(new URLSearchParams(corpo).get('code'));
    if (!usuario) return json(res, { error: 'invalid_grant' }, 400);
    const token = randomUUID();
    sessoes.set(token, usuario);
    return json(res, { access_token: token, token_type: 'Bearer', expires_in: 3600, scope: 'profile email' });
  }
  if (url.pathname === '/userinfo') {
    const usuario = sessoes.get((req.headers.authorization ?? '').replace('Bearer ', ''));
    return usuario ? json(res, { ...usuario, email_verified: true }) : json(res, { error: 'invalid_token' }, 401);
  }
  return json(res, { error: 'not_found' }, 404);
}).listen(PORTA, process.env.HOST ?? '127.0.0.1', () => console.log(`google falso em http://localhost:${PORTA}`));
