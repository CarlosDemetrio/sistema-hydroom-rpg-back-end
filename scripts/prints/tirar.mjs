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
 * `espera`: texto que diz que a tela carregou; sem ele, o nome do jogo.
 * `prepara` e `desfaz`: o que mudar no jogo antes da foto e devolver depois.
 * `antes`: o que tocar na tela antes da foto. `eu`: troca o que a tela recebe sobre a própria conta.
 */
const PRINTS = [
  { arquivo: 'meus-jogos-computador', conta: 'mestre', tela: COMPUTADOR, rota: () => '/mestre/jogos', altura: 620 },
  { arquivo: 'meus-jogos-escuro', conta: 'mestre', tela: COMPUTADOR, rota: () => '/mestre/jogos', altura: 620, aparencia: 'dark' },
  { arquivo: 'temas-celular', conta: 'mestre', tela: CELULAR, rota: () => '/mestre/jogos', temas: ['escama', 'runa', 'animus'] },
  // Todas as contas do roteiro já estão aprovadas: a resposta do servidor é trocada só nesta foto
  { arquivo: 'aguardando-celular', conta: 'caio', tela: CELULAR, rota: () => '/aguardando', espera: 'aguardando liberação',
    eu: { nome: 'Caio', email: 'caio@example.com', status: 'PENDENTE' } },
  { arquivo: 'pedido-de-entrada-computador', conta: 'mestre', tela: COMPUTADOR, rota: (e) => `/mestre/jogos/${e.jogoComPedido}`,
    espera: 'Pedidos', altura: 620 },
  { arquivo: 'formula-do-bonus-computador', conta: 'mestre', tela: COMPUTADOR, rota: () => '/mestre/config/bonus', espera: 'B.B.A',
    antes: abrirBba },
  { arquivo: 'bba-na-ficha-celular', conta: 'livia', tela: CELULAR, rota: (e) => `/jogador/fichas/${e.fichas.Bram}`, espera: 'Para rolar',
    antes: (pagina) => pagina.getByRole('button', { name: /^B\.B\.A: .*Ver de onde vem/ }).click() },
  { arquivo: 'criacao-ao-vivo-computador', conta: 'caio', tela: COMPUTADOR, espera: 'Força',
    rota: (e) => `/jogador/fichas/criar?fichaId=${e.rascunho}&passo=2`, antes: darPontos },
  { arquivo: 'formula-recusada-computador', conta: 'mestre', tela: COMPUTADOR, rota: () => '/mestre/config/bonus', espera: 'B.B.A',
    antes: escreverFormulaErrada },
  { arquivo: 'bloqueio-na-ficha-celular', conta: 'livia', tela: CELULAR, rota: (e) => `/jogador/fichas/${e.fichas.Bram}`, espera: 'Para rolar',
    prepara: (quem, e) => escudoDeBram(quem, e, 'equipar'), desfaz: (quem, e) => escudoDeBram(quem, e, 'desequipar'),
    antes: (pagina) => pagina.getByRole('button', { name: /^Bloqueio: .*Ver de onde vem/ }).click() },
  { arquivo: 'vantagem-na-ficha-celular', conta: 'livia', tela: CELULAR, rota: (e) => `/jogador/fichas/${e.fichas.Bram}?aba=vantagens`,
    espera: 'Treinamento em Combate Ofensivo', antes: abrirVantagem },
  { arquivo: 'vantagem-travada-celular', conta: 'livia', tela: CELULAR, rota: (e) => `/jogador/fichas/${e.fichas.Bram}?aba=vantagens`,
    espera: 'Comprar vantagem', antes: verVantagemTravada },
  { arquivo: 'nivel-na-ficha-celular', conta: 'livia', tela: CELULAR, rota: (e) => `/jogador/fichas/${e.fichas.Bram}?aba=ficha`, espera: 'Faltam' },
  { arquivo: 'carga-na-mochila-celular', conta: 'livia', tela: CELULAR, rota: (e) => `/jogador/fichas/${e.fichas.Bram}?aba=mochila`, espera: 'Alivie',
    prepara: porCotaNaMochila, desfaz: tirarCotaDaMochila },
  { arquivo: 'condicao-na-sessao-celular', conta: 'livia', tela: CELULAR, rota: (e) => `/jogador/fichas/${e.fichas.Bram}`, espera: 'Envenenado',
    prepara: envenenarBram, desfaz: curarBram },
  // O Mestre dá o dano pela tela e o celular do jogador, já aberto, muda sozinho
  { arquivo: 'dano-ao-vivo', aoVivo: true },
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
    await p.prepara?.(quem, exemplo);
    const fotos = p.aoVivo ? await danoAoVivo(quem, exemplo, p) : [];
    try {
      for (const tema of p.aoVivo ? [] : p.temas ?? ['escama']) fotos.push(await fotografar(quem[p.conta], exemplo, p, tema));
    } finally {
      await p.desfaz?.(quem, exemplo);
    }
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
  contexto.setDefaultTimeout(15_000);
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

async function fotografar(conta, exemplo, p, tema) {
  const { contexto, pagina } = await abrirTela(conta, exemplo, p, tema);
  if (p.antes) await p.antes(pagina);
  await pagina.waitForTimeout(800);
  const foto = await tirar(pagina, p);
  await contexto.close();
  return foto;
}

async function abrirTela(conta, exemplo, p, tema) {
  const { id } = await conta.api('GET', '/api/v1/usuarios/me');
  const contexto = await navegador.newContext({
    storageState: { cookies: conta.sessao.cookies, origins: [] },
    viewport: p.tela, deviceScaleFactor: 2, locale: 'pt-BR', reducedMotion: 'reduce',
    isMobile: p.tela === CELULAR, hasTouch: p.tela === CELULAR,
  });
  contexto.setDefaultTimeout(15_000);
  // O guia de primeiros passos e o convite para instalar cobririam a tela
  await contexto.addInitScript(([usuario, jogo, tema, aparencia]) => {
    localStorage.setItem('usuarioId', String(usuario));
    localStorage.setItem('currentGameId', String(jogo));
    localStorage.setItem('app-tema', tema);
    localStorage.setItem('app-theme', aparencia);
    for (const papel of ['mestre', 'jogador']) localStorage.setItem(`guia-visto-${usuario}-${papel}`, '1');
  }, [id, exemplo.jogoId, tema, p.aparencia ?? 'light']);
  const pagina = await contexto.newPage();
  if (p.eu) await pagina.route('**/api/v1/usuarios/me', (rota) => rota.fulfill({ json: p.eu }));
  await pagina.goto(SITE + p.rota(exemplo));
  await pagina.getByText(p.espera ?? JOGO).first().waitFor();
  await pagina.waitForLoadState('load');
  await conferirFontes(pagina, `${p.arquivo} (${tema})`);
  return { contexto, pagina };
}

async function tirar(pagina, p) {
  const foto = await pagina.screenshot({
    animations: 'disabled',
    clip: { x: 0, y: 0, width: p.tela.width, height: p.altura ?? p.tela.height },
  });
  return foto.toString('base64');
}

/** Abre a fórmula do B.B.A para editar. */
async function abrirBba(pagina) {
  await pagina.getByRole('button', { name: 'Ações de B.B.A' }).click();
  await pagina.getByRole('menuitem', { name: 'Editar' }).click();
  await pagina.getByRole('dialog').getByText('Fórmula', { exact: true }).first().waitFor();
}

/** Sigla de vantagem não entra em fórmula: a tela avisa antes de salvar. */
async function escreverFormulaErrada(pagina) {
  await abrirBba(pagina);
  await pagina.getByLabel('Fórmula', { exact: true }).fill('FOR + VTCO');
  await pagina.locator('[aria-invalid="true"]').waitFor();
}

/** O escudo vem no kit do guerreiro, guardado na mochila. */
async function escudoDeBram(quem, exemplo, acao) {
  const rota = `/api/v1/fichas/${exemplo.fichas.Bram}/itens`;
  const { equipados, inventario } = await quem.livia.api('GET', rota);
  const escudo = [...equipados, ...inventario].find((i) => i.nome === 'Escudo de Aço');
  if (escudo.equipado !== (acao === 'equipar')) await quem.livia.api('PATCH', `${rota}/${escudo.id}/${acao}`);
}

/** 27,2 kg a mais: Bram passa do limite de 48 kg. */
async function porCotaNaMochila(quem, exemplo) {
  await tirarCotaDaMochila(quem, exemplo);
  const { content } = await quem.livia.api('GET', `/api/v1/configuracoes/itens?jogoId=${exemplo.jogoId}&size=100`);
  const cota = content.find((i) => i.nome === 'Cota de Malha');
  await quem.livia.api('POST', `/api/v1/fichas/${exemplo.fichas.Bram}/itens`, { itemConfigId: cota.id, quantidade: 1 });
}

async function tirarCotaDaMochila(quem, exemplo) {
  const rota = `/api/v1/fichas/${exemplo.fichas.Bram}/itens`;
  const { inventario } = await quem.livia.api('GET', rota);
  for (const i of inventario.filter((x) => x.nome === 'Cota de Malha')) await quem.livia.api('DELETE', `${rota}/${i.id}`);
}

async function envenenarBram(quem, exemplo) {
  await curarBram(quem, exemplo);
  const condicoes = await quem.mestre.api('GET', `/api/v1/configuracoes/condicoes?jogoId=${exemplo.jogoId}`);
  await quem.mestre.api('POST', `/api/v1/fichas/${exemplo.fichas.Bram}/condicoes`,
    { condicaoId: condicoes.find((c) => c.nome === 'Envenenado').id });
}

async function curarBram(quem, exemplo) {
  const rota = `/api/v1/fichas/${exemplo.fichas.Bram}/condicoes`;
  for (const c of await quem.mestre.api('GET', rota)) await quem.mestre.api('DELETE', `${rota}/${c.id}`);
}

async function abrirVantagem(pagina) {
  await pagina.getByRole('button', { name: /Treinamento em Combate Ofensivo/ }).click();
  await pagina.getByRole('button', { name: /Subir para o nível 2/ }).waitFor();
}

async function verVantagemTravada(pagina) {
  await pagina.getByRole('button', { name: 'Comprar vantagem' }).click();
  await pagina.getByText(/^Ainda não/).first().click();
  await pagina.getByLabel('Buscar vantagem').last().fill('Domínio de Força');
  await pagina.getByText(/Requer Capacidade de Força Máxima/).first().waitFor();
}

/** Três toques em Força: os bônus ao lado mudam sem gravar nada. */
async function darPontos(pagina) {
  const mais = pagina.getByRole('button', { name: 'Aumentar Força' });
  for (let i = 0; i < 3; i++) await mais.click();
}

/** Duas telas abertas ao mesmo tempo: dano no Painel do Mestre, ficha no celular da jogadora. */
async function danoAoVivo(quem, exemplo) {
  const ficha = exemplo.fichas.Bram;
  const vida = async () => (await quem.mestre.api('GET', `/api/v1/fichas/${ficha}/resumo`)).vidaAtual;
  const painel = { tela: { width: 1100, height: 844 }, rota: () => '/mestre/dashboard', espera: 'Bram' };
  const celular = { tela: CELULAR, rota: () => `/jogador/fichas/${ficha}`, espera: 'Para rolar' };
  const antes = await vida();
  const mestre = await abrirTela(quem.mestre, exemplo, painel, 'escama');
  const jogadora = await abrirTela(quem.livia, exemplo, celular, 'escama');
  try {
    await mestre.pagina.getByRole('button', { name: 'Dano ou cura em Bram' }).click();
    const quantia = mestre.pagina.locator('#painel-vida-quantia');
    await quantia.fill('1');
    await mestre.pagina.getByRole('button', { name: 'Dano', exact: true }).click();
    await jogadora.pagina.waitForFunction((v) => new RegExp(`\\b${v}\\s*(/|de)\\s*\\d`).test(document.body.innerText), antes - 1,
      { timeout: 10_000 });
    await quantia.waitFor({ state: 'hidden' });
    await mestre.pagina.waitForTimeout(800);
    return [await tirar(mestre.pagina, painel), await tirar(jogadora.pagina, celular)];
  } finally {
    await quem.mestre.api('PUT', `/api/v1/fichas/${ficha}/vida`, { vidaAtual: antes });
    await Promise.all([mestre.contexto.close(), jogadora.contexto.close()]);
  }
}

/** Sem a fonte do tema, o navegador põe outra no lugar sem avisar, e o print sai errado. */
async function conferirFontes(pagina, print) {
  await pagina.locator('h1').first().waitFor({ state: 'attached' });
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
