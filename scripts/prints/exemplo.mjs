// O jogo de exemplo da documentação, criado pela API como uma pessoa faria. Tudo inventado.
// Pode rodar de novo: o que já existe, pelo nome, é aproveitado.

export const JOGO = 'As Cinzas de Varnholt';

const JOGOS = [
  { nome: JOGO, descricao: 'A cidade queimou há dez anos. Alguém voltou a acender as forjas.', jogadores: ['caio', 'livia'] },
  { nome: 'O Farol de Ambrel', descricao: 'Um farol que só acende quando não há navio no mar.', jogadores: ['livia'] },
  { nome: 'Sob o Sal', descricao: 'Exploração nas minas antigas, para grupos pequenos.', jogadores: [] },
];

const PERSONAGENS = [
  { nome: 'Ilka', de: 'caio', classe: 'Arqueiro', genero: 'Feminino', foco: ['AGI', 'INTU', 'VIG'], dano: 1,
    aparencia: { altura: 168, peso: 58, idade: 24, olhos: 'verdes', cabelo: 'ruivo', pele: 'clara', origem: 'Bosque de Varn' } },
  { nome: 'Sorel', de: 'caio', classe: 'Mago', genero: 'Feminino', foco: ['INT', 'SAB', 'VIG'], dano: 0,
    aparencia: { altura: 172, peso: 61, idade: 41, olhos: 'cinzentos', cabelo: 'grisalho', pele: 'parda', origem: 'Torre do Cais' } },
  { nome: 'Bram', de: 'livia', classe: 'Guerreiro', genero: 'Masculino', foco: ['FOR', 'VIG', 'AGI'], dano: 3,
    aparencia: { altura: 186, peso: 92, idade: 33, olhos: 'castanhos', cabelo: 'preto', pele: 'negra', origem: 'Forjas de Varnholt' } },
  { nome: 'Tavo', de: 'livia', classe: 'Ladrão', genero: 'Masculino', foco: ['AGI', 'AST', 'VIG'], dano: 0,
    aparencia: { altura: 165, peso: 60, idade: 19, olhos: 'âmbar', cabelo: 'castanho', pele: 'morena', origem: 'Mercado Baixo' } },
];

const NPCS = [
  { nome: 'Capitã Merrow', classe: 'Guerreiro', genero: 'Feminino', descricao: 'Comanda a guarda e sabe mais do incêndio do que conta.' },
  { nome: 'Lobo das Cinzas', classe: 'Berserker', genero: 'Outro', descricao: 'Ronda as ruínas à noite.' },
];

/** Fica em rascunho, para o print da criação. */
const RASCUNHO = { nome: 'Nara', de: 'caio', classe: 'Guerreiro', genero: 'Feminino' };

/** Caio pede para entrar neste jogo e ninguém responde. */
const JOGO_COM_PEDIDO = 'O Farol de Ambrel';

/** Nomes que aparecem nas telas no lugar dos nomes das contas de teste. */
const NOMES = { mestre: 'Marina', caio: 'Caio', livia: 'Lívia' };

/** @param quem contas já com sessão: { admin, mestre, caio, livia }, cada uma com `api(metodo, rota, corpo)` */
export async function criarExemplo(quem) {
  for (const conta of ['mestre', 'caio', 'livia']) {
    const eu = await quem[conta].api('GET', '/api/v1/usuarios/me');
    if (eu.status === 'PENDENTE') {
      // Conta pendente não recebe o próprio id
      const { content: [{ id }] } = await quem.admin.api('GET', `/api/v1/admin/usuarios?search=${encodeURIComponent(eu.email)}`);
      await quem.admin.api('PUT', `/api/v1/admin/usuarios/${id}/status`,
        { status: 'ATIVO', novaRole: conta === 'mestre' ? 'MESTRE' : 'JOGADOR' });
    }
    if (eu.nome !== NOMES[conta]) await quem[conta].api('PUT', '/api/v1/usuarios/me', { nome: NOMES[conta] });
  }

  const meus = await quem.mestre.api('GET', '/api/v1/jogos/meus');
  const ids = {};
  for (const jogo of JOGOS) {
    const id = meus.find((j) => j.nome === jogo.nome)?.id
      ?? (await quem.mestre.api('POST', '/api/v1/jogos', { nome: jogo.nome, descricao: jogo.descricao })).id;
    ids[jogo.nome] = id;
    for (const jogador of jogo.jogadores) await entrar(quem, id, jogador);
  }

  const jogoComPedido = ids[JOGO_COM_PEDIDO];
  const { status } = await quem.caio.api('GET', `/api/v1/jogos/${jogoComPedido}/participantes/meu-status`)
    .catch(() => ({})) ?? {};
  if (status !== 'PENDENTE') await quem.caio.api('POST', `/api/v1/jogos/${jogoComPedido}/participantes/solicitar`, {});

  const jogoId = ids[JOGO];
  const listas = await listasDoJogo(quem.mestre, jogoId);
  const fichas = {};
  const prontas = await quem.mestre.api('GET', `/api/v1/jogos/${jogoId}/fichas`);
  for (const p of PERSONAGENS) {
    fichas[p.nome] = prontas.find((f) => f.nome === p.nome)?.id ?? await criarPersonagem(quem, jogoId, listas, p);
  }
  const npcs = await quem.mestre.api('GET', `/api/v1/jogos/${jogoId}/npcs`);
  for (const n of NPCS) {
    if (npcs.some((x) => x.nome === n.nome)) continue;
    await quem.mestre.api('POST', `/api/v1/jogos/${jogoId}/npcs`,
      { ...perfil(listas, n), nome: n.nome, descricao: n.descricao, visivelGlobalmente: false });
  }
  const minhas = await quem.caio.api('GET', `/api/v1/jogos/${jogoId}/fichas/minhas`);
  const rascunho = minhas.find((f) => f.nome === RASCUNHO.nome)?.id
    ?? (await quem.caio.api('POST', `/api/v1/jogos/${jogoId}/fichas`, { jogoId, nome: RASCUNHO.nome, ...perfil(listas, RASCUNHO) })).id;
  return { jogoId, fichas, jogoComPedido, rascunho };
}

async function entrar(quem, jogoId, jogador) {
  const eu = await quem[jogador].api('GET', '/api/v1/usuarios/me');
  const rota = `/api/v1/jogos/${jogoId}/participantes`;
  const achar = async () => (await quem.mestre.api('GET', rota)).find((p) => p.usuarioId === eu.id);
  if (!await achar()) await quem[jogador].api('POST', `${rota}/solicitar`, {});
  const pedido = await achar();
  if (pedido.status === 'PENDENTE') await quem.mestre.api('PUT', `${rota}/${pedido.id}/aprovar`);
}

async function listasDoJogo(mestre, jogoId) {
  const nomes = ['racas', 'classes', 'generos', 'indoles', 'presencas'];
  const listas = await Promise.all(nomes.map((n) => mestre.api('GET', `/api/v1/configuracoes/${n}?jogoId=${jogoId}`)));
  return Object.fromEntries(nomes.map((n, i) => [n, listas[i]]));
}

function perfil(listas, p) {
  const id = (lista, nome) => {
    const achado = listas[lista].find((x) => x.nome === nome);
    if (!achado) throw new Error(`O jogo padrão não tem "${nome}" em ${lista}`);
    return achado.id;
  };
  return {
    racaId: id('racas', 'Humano'), classeId: id('classes', p.classe), generoId: id('generos', p.genero),
    indoleId: id('indoles', 'Neutro'), presencaId: id('presencas', 'Leal'),
  };
}

async function criarPersonagem(quem, jogoId, listas, p) {
  const dono = quem[p.de];
  const { id } = await dono.api('POST', `/api/v1/jogos/${jogoId}/fichas`, { jogoId, nome: p.nome, ...perfil(listas, p) });
  await dono.api('PUT', `/api/v1/fichas/${id}/aparencia`, p.aparencia);
  await escolherKit(dono, id);
  await dono.api('PUT', `/api/v1/fichas/${id}/completar`);
  await quem.mestre.api('PUT', `/api/v1/fichas/${id}/xp`, { xp: 6000, motivo: 'As ruínas da ponte' });
  await gastarPontosDeAtributo(dono, id, p.foco);
  if (p.dano) {
    const { vidaTotal } = await dono.api('GET', `/api/v1/fichas/${id}/resumo`);
    await dono.api('PUT', `/api/v1/fichas/${id}/vida`, { vidaAtual: Math.max(1, vidaTotal - p.dano) });
  }
  return id;
}

/** Fica com a primeira opção de cada escolha do kit. */
async function escolherKit(dono, id) {
  const kit = await dono.api('GET', `/api/v1/fichas/${id}/kit-inicial`);
  if (!kit.temKit) return;
  await dono.api('PUT', `/api/v1/fichas/${id}/kit-inicial`, {
    escolhas: kit.grupos.map(({ opcoes: [o] }) => ({ origem: o.origem, equipamentoId: o.equipamentoId })),
  });
}

/** Metade dos pontos no atributo principal da classe, o resto nos outros dois. */
async function gastarPontosDeAtributo(dono, id, [primeiro, segundo, terceiro]) {
  const { pontosAtributoDisponiveis: pontos } = await dono.api('GET', `/api/v1/fichas/${id}/resumo`);
  const a = Math.ceil(pontos / 2);
  const b = Math.ceil((pontos - a) / 2);
  const soma = { [primeiro]: a, [segundo]: b, [terceiro]: pontos - a - b };
  const atributos = await dono.api('GET', `/api/v1/fichas/${id}/atributos`);
  await dono.api('PUT', `/api/v1/fichas/${id}/atributos`, atributos.map((x) => ({
    atributoConfigId: x.atributoConfigId, base: x.base, outros: x.outros,
    nivel: x.nivel + (soma[x.atributoAbreviacao] ?? 0),
  })));
}
