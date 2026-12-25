// Refaz os prints da documentação: cria o jogo de exemplo e fotografa cada tela.
// Só contra o ambiente de desenvolvimento, com a entrada de teste. Uso no README desta pasta.
import { mkdir, writeFile } from 'node:fs/promises';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { chromium } from 'playwright';
import { criarExemplo, JOGO } from './exemplo.mjs';

const SITE = process.env.SITE ?? 'http://localhost:4201';
const DESTINO = resolve(process.env.DESTINO ?? join(dirname(fileURLToPath(import.meta.url)), '../../docs/wiki/imagens'));
const TODOS = process.argv.includes('--todos');
const SO = process.argv.find((a) => a.startsWith('--so='))?.slice(5);

if (!['localhost', '127.0.0.1'].includes(new URL(SITE).hostname)) {
  throw new Error('Este roteiro cria contas e jogos: só roda contra o próprio computador.');
}

/** Conta do roteiro e o nome dela na lista da entrada de teste. */
const CONTAS = { admin: 'Admin QA', mestre: 'Mestre QA', caio: 'Jogador QA', livia: 'Segundo Jogador QA' };
const COMPUTADOR = { width: 1440, height: 900 };
const CELULAR = { width: 390, height: 844 };

/**
 * `quando`: pacote que ainda vai mudar a tela. Sem `--todos`, esses ficam de fora.
 * `temas`: uma foto só com a tela em cada tema, lado a lado.
 */
const PRINTS = [
  { arquivo: 'meus-jogos-computador', conta: 'mestre', tela: COMPUTADOR, rota: () => '/mestre/jogos', altura: 620 },
  { arquivo: 'meus-jogos-escuro', conta: 'mestre', tela: COMPUTADOR, rota: () => '/mestre/jogos', altura: 620, aparencia: 'dark' },
  { arquivo: 'temas-celular', conta: 'mestre', tela: CELULAR, rota: () => '/mestre/jogos', temas: ['escama', 'runa', 'animus'] },
  { arquivo: 'painel-computador', conta: 'mestre', tela: COMPUTADOR, rota: () => '/mestre/dashboard', quando: 'FE-94' },
  { arquivo: 'bonus-computador', conta: 'mestre', tela: COMPUTADOR, rota: () => '/mestre/config/bonus', quando: 'FE-96' },
  { arquivo: 'sessao-celular', conta: 'livia', tela: CELULAR, rota: (e) => `/jogador/fichas/${e.fichas.Bram}`, quando: 'FE-121' },
  { arquivo: 'criacao-celular', conta: 'caio', tela: CELULAR, rota: () => '/jogador/fichas/criar', quando: 'FE-122' },
];

const navegador = await chromium.launch();
try {
  const quem = {};
  for (const [conta, nome] of Object.entries(CONTAS)) quem[conta] = await entrar(nome);
  const exemplo = await criarExemplo(quem);
  await mkdir(DESTINO, { recursive: true });

  for (const p of PRINTS) {
    if (SO ? p.arquivo !== SO : p.quando && !TODOS) continue;
    const fotos = [];
    for (const tema of p.temas ?? ['escama']) fotos.push(await fotografar(quem[p.conta], exemplo, p, tema));
    const webp = await paraWebp(fotos);
    await writeFile(join(DESTINO, `${p.arquivo}.webp`), webp);
    console.log(`${p.arquivo}.webp  ${Math.round(webp.length / 1024)} KB`);
  }
} finally {
  await navegador.close();
}

/** Entra pela tela de login, como uma pessoa, e devolve a sessão. */
async function entrar(nome) {
  const contexto = await navegador.newContext({ locale: 'pt-BR' });
  const pagina = await contexto.newPage();
  await pagina.goto(`${SITE}/login`);
  await pagina.getByRole('button', { name: 'Entrar com Google' }).click();
  await pagina.getByRole('link', { name: nome, exact: true }).click();
  await pagina.waitForURL((url) => url.href.startsWith(SITE) && !url.pathname.startsWith('/login'));
  const sessao = await contexto.storageState();
  await pagina.close();

  const api = async (metodo, rota, corpo) => {
    const r = await contexto.request.fetch(SITE + rota, { method: metodo, data: corpo });
    if (!r.ok()) throw new Error(`${metodo} ${rota} como ${nome}: ${r.status()} ${await r.text()}`);
    const texto = await r.text();
    return texto ? JSON.parse(texto) : null;
  };
  return { api, sessao };
}

async function fotografar({ api, sessao }, exemplo, p, tema) {
  const { id } = await api('GET', '/api/v1/usuarios/me');
  const contexto = await navegador.newContext({
    storageState: { cookies: sessao.cookies, origins: [] },
    viewport: p.tela, deviceScaleFactor: 2, locale: 'pt-BR', reducedMotion: 'reduce',
    isMobile: p.tela === CELULAR, hasTouch: p.tela === CELULAR,
  });
  // O guia de primeiros passos e o convite para instalar cobririam a tela
  await contexto.addInitScript(([usuario, jogo, tema, aparencia]) => {
    localStorage.setItem('usuarioId', String(usuario));
    localStorage.setItem('currentGameId', String(jogo));
    localStorage.setItem('app-tema', tema);
    localStorage.setItem('app-theme', aparencia);
    for (const papel of ['mestre', 'jogador']) localStorage.setItem(`guia-visto-${usuario}-${papel}`, '1');
  }, [id, exemplo.jogoId, tema, p.aparencia ?? 'light']);
  const pagina = await contexto.newPage();
  await pagina.goto(SITE + p.rota(exemplo));
  await pagina.getByText(p.espera ?? JOGO).first().waitFor();
  await pagina.waitForLoadState('load');
  await conferirFontes(pagina, `${p.arquivo} (${tema})`);
  await pagina.waitForTimeout(800);
  const foto = await pagina.screenshot({
    animations: 'disabled',
    clip: { x: 0, y: 0, width: p.tela.width, height: p.altura ?? p.tela.height },
  });
  await contexto.close();
  return foto.toString('base64');
}

/** Sem a fonte do tema, o navegador põe outra no lugar sem avisar, e o print sai errado. */
async function conferirFontes(pagina, print) {
  const faltam = await pagina.evaluate(async () => {
    await document.fonts.ready;
    const raiz = getComputedStyle(document.documentElement);
    const titulo = getComputedStyle(document.querySelector('h1'));
    const primeira = (lista) => lista.split(',')[0].trim().replace(/['"]/g, '');
    const doTema = ['--app-fonte-titulo', '--app-fonte'].map((nome) => primeira(raiz.getPropertyValue(nome)));
    const carregadas = [...document.fonts].filter((f) => f.status === 'loaded').map((f) => primeira(f.family));
    const faltam = doTema.filter((nome) => !nome || !carregadas.includes(nome));
    if (primeira(titulo.fontFamily) !== doTema[0]) faltam.push(`título em ${primeira(titulo.fontFamily)}`);
    return faltam;
  });
  if (faltam.length) throw new Error(`${print}: a fonte do tema não carregou (${faltam.join(', ')}). Confira se as telas servem /fontes/.`);
}

/** Junta as fotos lado a lado e converte no próprio navegador, sem programa a mais. */
async function paraWebp(fotos) {
  const pagina = await navegador.newPage();
  const dados = await pagina.evaluate(async (fotos) => {
    const imagens = await Promise.all(fotos.map(async (f) => {
      const imagem = new Image();
      imagem.src = `data:image/png;base64,${f}`;
      await imagem.decode();
      return imagem;
    }));
    const vao = imagens.length > 1 ? 48 : 0;
    const folha = document.createElement('canvas');
    folha.width = imagens.reduce((soma, i) => soma + i.width, 0) + vao * (imagens.length - 1);
    folha.height = Math.max(...imagens.map((i) => i.height));
    const pincel = folha.getContext('2d');
    let x = 0;
    for (const i of imagens) {
      pincel.drawImage(i, x, 0);
      x += i.width + vao;
    }
    return folha.toDataURL('image/webp', 0.85).split(',')[1];
  }, fotos);
  await pagina.close();
  return Buffer.from(dados, 'base64');
}
