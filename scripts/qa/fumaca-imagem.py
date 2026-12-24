#!/usr/bin/env python3
"""Partidas e fumaça das imagens api:jvm e api:nativa (workflow teste-nativo.yml). Só dados de mentira."""
import json, os, re, statistics, subprocess, threading, time, urllib.parse, urllib.request, urllib.error
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

BASE = "http://127.0.0.1:8081"
resumo = open(os.environ["GITHUB_STEP_SUMMARY"], "a")
def anotar(linha=""):
    print(linha, flush=True)
    resumo.write(linha + "\n")
    resumo.flush()

def sh(*a, check=True):
    r = subprocess.run(a, capture_output=True, text=True)
    if check and r.returncode:
        raise RuntimeError(f"{' '.join(a[:3])}: {r.stderr.strip()}")
    return r.stdout + r.stderr

def sql(banco, comando):
    return sh("psql", "-h", "127.0.0.1", "-U", "ficha", "-d", banco, "-v", "ON_ERROR_STOP=1", "-Atc", comando).strip()

# Google de mentira: só a troca do código e o perfil; a tela de autorização continua a do Google.
MESTRE = {"sub": "teste-1", "email": "teste@example.com", "name": "Pessoa Mestre", "email_verified": True}
JOGADOR = {"sub": "teste-2", "email": "jogador@example.com", "name": "Pessoa Jogadora", "email_verified": True}
PESSOA = dict(MESTRE)
class Google(BaseHTTPRequestHandler):
    def responder(self, corpo):
        dados = json.dumps(corpo).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(dados)))
        self.end_headers()
        self.wfile.write(dados)
    def do_POST(self):
        self.rfile.read(int(self.headers.get("Content-Length") or 0))
        self.responder({"access_token": "falso", "token_type": "Bearer", "expires_in": 3600, "scope": "profile email"})
    def do_GET(self):
        self.responder(PESSOA)
    def log_message(self, *a):
        pass
threading.Thread(target=ThreadingHTTPServer(("127.0.0.1", 9999), Google).serve_forever, daemon=True).start()

class SemRedirecionar(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *a):
        return None
http = urllib.request.build_opener(SemRedirecionar)

class Navegador:
    sessao = None
    def pedir(self, caminho, corpo=None, metodo=None):
        cabecalhos = {"Content-Type": "application/json"}
        if self.sessao:
            cabecalhos["Cookie"] = "SESSIONID=" + self.sessao
        dados = json.dumps(corpo).encode() if corpo is not None else None
        try:
            r = http.open(urllib.request.Request(BASE + caminho, data=dados, headers=cabecalhos, method=metodo), timeout=60)
        except urllib.error.HTTPError as erro:
            r = erro
        for c in r.headers.get_all("Set-Cookie") or []:
            if c.startswith("SESSIONID="):
                self.sessao = c.split(";")[0].split("=", 1)[1]
        return r.status, r.headers, r.read().decode(errors="replace")

    def entrar(self, pessoa=MESTRE):
        PESSOA.clear()
        PESSOA.update(pessoa)
        status, cab, _ = self.pedir("/oauth2/authorization/google")
        destino = cab.get("Location", "")
        confere(status == 302 and destino.startswith("https://accounts.google.com/"),
                f"/oauth2/authorization/google: {status} para {destino[:40]}")
        estado = urllib.parse.parse_qs(urllib.parse.urlparse(destino).query)["state"][0]
        status, cab, _ = self.pedir("/login/oauth2/code/google?" + urllib.parse.urlencode({"code": "falso", "state": estado}))
        destino = cab.get("Location", "")
        confere(status == 302 and "error" not in destino, f"retorno do login: {status} para {destino}")

class Falhou(Exception):
    pass
def confere(condicao, texto):
    if not condicao:
        raise Falhou(texto)

def parar():
    sh("docker", "rm", "-f", "api", check=False)

def subir(imagem, banco):
    parar()
    variaveis = {
        "SPRING_PROFILES_ACTIVE": "prod", "PORT": "8081",
        "SPRING_DATASOURCE_URL": f"jdbc:postgresql://127.0.0.1:5432/{banco}",
        "DB_USERNAME": "ficha", "DB_PASSWORD": "descartavel",
        "GOOGLE_CLIENT_ID": "falso", "GOOGLE_CLIENT_SECRET": "falso",
        "FRONTEND_URL": "http://telas.teste",
        # o Mestre de mentira é administrador: conta nova pode nascer pendente de aprovação
        "APP_ADMIN_SEEDEMAILS": MESTRE["email"],
    }
    # o tamanho da instância na Cloudflare: 1 vCPU e 2 GiB (FUMACA_MEMORIA muda o da nativa)
    memoria = os.environ.get("FUMACA_MEMORIA", "2g") if imagem.endswith("nativa") else "2g"
    args = ["docker", "run", "-d", "--name", "api", "--network", "host", "--cpus=1",
            f"--memory={memoria}", f"--memory-swap={memoria}"]
    for k, v in variaveis.items():
        args += ["-e", f"{k}={v}"]
    inicio = time.monotonic()
    sh(*args, imagem,
       "--server.servlet.session.cookie.secure=false",
       # só nesta fumaça: o corpo do health diz qual parte falhou
       "--management.endpoint.health.show-details=always",
       # o roteiro faz muito mais de 100 pedidos por minuto
       "--app.rate-limit.general.capacity=10000",
       "--app.rate-limit.auth.capacity=1000",
       "--spring.security.oauth2.client.provider.google.token-uri=http://127.0.0.1:9999/token",
       "--spring.security.oauth2.client.provider.google.user-info-uri=http://127.0.0.1:9999/userinfo")
    while True:
        try:
            if Navegador().pedir("/actuator/health/liveness")[0] == 200:
                return time.monotonic() - inicio
        except OSError:
            pass
        if sh("docker", "inspect", "-f", "{{.State.Running}}", "api").strip() != "true":
            raise Falhou("o programa parou durante a partida")
        if time.monotonic() - inicio > 180:
            raise Falhou("não respondeu em 180 s")
        time.sleep(0.05)

def guardar_log(nome, etapa):
    with open(f"log/{nome}-{etapa}.log", "w") as f:
        f.write(sh("docker", "logs", "api", check=False))

def causas(linhas):
    # o log de produção é JSON: a pilha vem numa linha só, com os "Caused by" dentro
    achadas = []
    for linha in linhas:
        try:
            dado = json.loads(linha)
            erro = dado.get("error") or {}
            if not erro and (dado.get("log") or {}).get("level") != "ERROR":
                continue
            achadas.append(f"{dado.get('message', '')} {erro.get('type', '')} {erro.get('message', '')}"[:600])
            achadas += [l[:600] for l in str(erro.get("stack_trace", "")).splitlines() if l.startswith("Caused by")]
        except (ValueError, AttributeError):
            if re.search(r"Exception|Error|Caused by|missing", linha):
                achadas.append(linha[:600])
    return achadas[:20] or [l[:600] for l in linhas[-30:]]

def fumaca(nome, banco):
    resultados, extra = [], {}
    def passo(titulo, funcao):
        try:
            detalhe = funcao() or ""
            resultados.append(("ok", titulo, detalhe))
        except Exception as erro:
            resultados.append(("FALHOU", titulo, f"{type(erro).__name__}: {erro}"))
    eu, sem = Navegador(), Navegador()

    def saude():
        notas = []
        for caminho in ("/actuator/health", "/api/public/health"):
            inicio, primeiro = time.monotonic(), None
            while True:
                status, _, corpo = sem.pedir(caminho)
                if status == 200:
                    break
                primeiro = primeiro or f"{status} {corpo[:700]}"
                confere(time.monotonic() - inicio < 30, f"{caminho}: {primeiro}")
                time.sleep(0.5)
            if primeiro:
                notas.append(f"{caminho} ficou 200 depois de {time.monotonic() - inicio:.1f} s; antes: {primeiro}")
        return "; ".join(notas)
    def tabelas():
        n = int(sql(banco, "select count(*) from information_schema.tables where table_schema='public'"))
        confere(n > 40 and sql(banco, "select to_regclass('spring_session')") == "spring_session", f"{n} tabelas")
        return f"{n} tabelas"
    def sem_sessao():
        status = sem.pedir("/api/v1/usuarios/me")[0]
        confere(status == 401, f"{status}")
    def login():
        eu.entrar()
        status, _, corpo = eu.pedir("/api/v1/usuarios/me")
        confere(status == 200, f"/api/v1/usuarios/me depois do login: {status} {corpo[:200]}")
    def sessao_no_banco():
        n = int(sql(banco, "select count(*) from spring_session where principal_name is not null"))
        confere(n >= 1, "nenhuma sessão com usuário na tabela")
        return f"{n} sessão(ões) com usuário"
    def rotas():
        # o primeiro login nasce JOGADOR; vira MESTRE no banco descartável e entra de novo
        sql(banco, "update usuarios set role='MESTRE' where email='teste@example.com'")
        eu.sessao = None
        eu.entrar()
        falhas, extra["respostas"] = roteiro(eu, banco)
        extra["falhas"] = falhas
        confere(not falhas, f"{len(falhas)} bloco(s) com falha, detalhe abaixo")
        return f"{len(extra['respostas'])} chamadas"

    def depois_de_reiniciar():
        guardar_log(nome, "antes-de-reiniciar")
        subir(f"api:{nome}", banco)
        status = eu.pedir("/api/v1/usuarios/me")[0]
        confere(status == 200, f"sessão antiga depois de reiniciar: {status}")
        confere("Dado de sessão ilegível" not in sh("docker", "logs", "api"), "sessão ilegível no log")

    passo("health 200", saude)
    passo("tabelas criadas", tabelas)
    passo("API sem sessão responde 401", sem_sessao)
    passo("redireciona ao Google e completa o login (Google de mentira)", login)
    passo("sessão gravada no banco", sessao_no_banco)
    passo("uma leitura e uma gravação de cada família", rotas)
    passo("login continua valendo depois de reiniciar", depois_de_reiniciar)
    return resultados, extra

# ---- uma leitura e uma gravação de cada família ----

DATA = re.compile(r"\d{4}-\d{2}-\d{2}([T ][\d:.]+(Z|[+-][\d:]+)?)?")

def mascarar(v):
    """Tira datas e ignora a ordem das listas, para comparar as respostas das duas imagens."""
    if isinstance(v, dict):
        return {k: mascarar(x) for k, x in sorted(v.items()) if k != "timestamp"}
    if isinstance(v, list):
        return [mascarar(x) for x in v]
    return DATA.sub("<data>", v) if isinstance(v, str) else v

def roteiro(m, banco):
    """Devolve (falhas, respostas). Cada bloco é independente: uma falha não esconde as outras famílias."""
    falhas, respostas = [], {}

    def p(rotulo, metodo, caminho, corpo=None, esperado=200, quem=None):
        status, _, texto = (quem or m).pedir(caminho, corpo, metodo)
        try:
            dado = json.loads(texto) if texto else None
        except ValueError:
            dado = texto
        respostas[rotulo] = [status, mascarar(dado)]
        aceitos = esperado if isinstance(esperado, tuple) else (esperado,)
        if status not in aceitos:
            raise Falhou(f"{rotulo}: {metodo} {caminho} deu {status}, esperado {aceitos[0]}: {texto[:250]}")
        return dado

    def bloco(nome, funcao):
        try:
            funcao()
        except Exception as erro:
            falhas.append((nome, f"{type(erro).__name__}: {erro}"))

    def primeiro(lista):
        lista = lista["content"] if isinstance(lista, dict) else lista
        confere(lista, "lista vazia")
        return lista[0]

    jogo = p("jogo criar", "POST", "/api/v1/jogos", {"nome": "Jogo da fumaça"}, 201)["id"]
    cfg = "/api/v1/configuracoes"
    ids = {}

    def lista(familia):
        return p(f"{familia} listar", "GET", f"{cfg}/{familia}?jogoId={jogo}")

    def familia(nome, base, corpo, mudanca, listar=None):
        def passos():
            criado = p(f"{nome} criar", "POST", base, corpo, 201)
            ids[nome] = criado["id"]
            p(f"{nome} mudar", "PUT", f"{base}/{criado['id']}", mudanca)
            p(f"{nome} ler", "GET", f"{base}/{criado['id']}")
            p(f"{nome} listar", "GET", listar or f"{base}?jogoId={jogo}")
        bloco(f"configuração: {nome}", passos)

    j = {"jogoId": jogo}
    familia("atributos", f"{cfg}/atributos", {**j, "nome": "Sorte Fumaça", "abreviacao": "SFM", "formulaImpeto": "total*2", "valorMinimo": 0, "valorMaximo": 50, "ordemExibicao": 90}, {"descricao": "mudado"})
    familia("bonus", f"{cfg}/bonus", {**j, "nome": "Bônus Fumaça", "sigla": "BFM", "formulaBase": "nivel+1", "ordemExibicao": 90}, {"descricao": "mudado"})
    familia("tipos-aptidao", f"{cfg}/tipos-aptidao", {**j, "nome": "Tipo Fumaça", "ordemExibicao": 90}, {"descricao": "mudado"})
    familia("aptidoes", f"{cfg}/aptidoes", {**j, "tipoAptidaoId": ids.get("tipos-aptidao"), "nome": "Aptidão Fumaça", "ordemExibicao": 90}, {"descricao": "mudado"})
    familia("classes", f"{cfg}/classes", {**j, "nome": "Classe Fumaça", "ordemExibicao": 90}, {"descricao": "mudado"})
    familia("racas", f"{cfg}/racas", {**j, "nome": "Raça Fumaça", "ordemExibicao": 90}, {"descricao": "mudado"})
    for f, nome in (("generos", "Gênero Fumaça"), ("indoles", "Índole Fumaça"), ("presencas", "Presença Fumaça")):
        familia(f, f"{cfg}/{f}", {**j, "nome": nome, "ordemExibicao": 90}, {"descricao": "mudado"})
    familia("membros-corpo", f"{cfg}/membros-corpo", {**j, "nome": "Cauda Fumaça", "porcentagemVida": 0.10, "ordemExibicao": 90}, {"porcentagemVida": 0.15})
    familia("dados-prospeccao", f"{cfg}/dados-prospeccao", {**j, "nome": "d7 Fumaça", "numeroFaces": 7, "ordemExibicao": 90}, {"descricao": "mudado"})
    familia("vantagens", f"{cfg}/vantagens", {**j, "nome": "Vantagem Fumaça", "sigla": "VFM", "nivelMaximo": 3, "formulaCusto": "nivel*1", "ordemExibicao": 90, "tipoVantagem": "VANTAGEM"}, {"descricao": "mudado"})
    familia("raridades-item", f"{cfg}/raridades-item", {**j, "nome": "Raridade Fumaça", "cor": "#123456", "ordemExibicao": 90, "podeJogadorAdicionar": True}, {"descricao": "mudado"})
    familia("tipos-item", f"{cfg}/tipos-item", {**j, "nome": "Tipo de item Fumaça", "categoria": "ARMA", "ordemExibicao": 90}, {"descricao": "mudado"})
    familia("itens", f"{cfg}/itens", {**j, "nome": "Adaga Fumaça", "raridadeId": ids.get("raridades-item"), "tipoId": ids.get("tipos-item"), "peso": 1.5, "nivelMinimo": 1, "duracaoPadrao": 5, "ordemExibicao": 90}, {"descricao": "mudado"})
    familia("npc-dificuldades", f"{cfg}/npc-dificuldades", {**j, "nome": "Dificuldade Fumaça", "foco": "FISICO", "ordemExibicao": 90, "valoresAtributo": []}, {**j, "nome": "Dificuldade Fumaça 2", "foco": "FISICO", "ordemExibicao": 90, "valoresAtributo": []})
    extra = f"/api/jogos/{jogo}/config"
    familia("categorias-vantagem", f"{extra}/categorias-vantagem", {**j, "nome": "Categoria Fumaça", "cor": "#123456", "ordemExibicao": 90}, {"nome": "Categoria Fumaça 2"}, f"{extra}/categorias-vantagem")
    familia("habilidades", f"{extra}/habilidades", {"nome": "Habilidade Fumaça", "ordemExibicao": 90}, {"descricao": "mudado"}, f"{extra}/habilidades")
    familia("pontos-vantagem", f"{extra}/pontos-vantagem", {**j, "nivel": 99, "pontosGanhos": 2}, {"pontosGanhos": 3}, f"{extra}/pontos-vantagem")

    def niveis():
        n = primeiro(lista("niveis"))
        p("niveis mudar", "PUT", f"{cfg}/niveis/{n['id']}", {"xpNecessaria": n.get("xpNecessaria", 0)})
    bloco("configuração: níveis", niveis)

    def liga_raca_classe():
        raca, classe = f"{cfg}/racas/{ids['racas']}", f"{cfg}/classes/{ids['classes']}"
        atributo, vantagem = ids["atributos"], ids["vantagens"]
        p("raça bônus de atributo", "POST", f"{raca}/bonus-atributos", {"atributoId": atributo, "bonus": 2}, 201)
        p("raça classe permitida", "POST", f"{raca}/classes-permitidas", {"classeId": ids["classes"]}, 201)
        p("raça pontos", "POST", f"{raca}/pontos-config", {"nivel": 1, "pontosAtributo": 1, "pontosVantagem": 1}, 201)
        p("classe bônus", "POST", f"{classe}/bonus", {"bonusId": ids["bonus"], "valorPorNivel": 1.5}, 201)
        p("classe bônus de aptidão", "POST", f"{classe}/aptidao-bonus", {"aptidaoId": ids["aptidoes"], "bonus": 1}, 201)
        p("classe pontos", "POST", f"{classe}/pontos-config", {"nivel": 1, "pontosAtributo": 1, "pontosVantagem": 10}, 201)
        p("classe equipamento inicial", "POST", f"{classe}/equipamentos-iniciais", {"itemConfigId": ids["itens"], "obrigatorio": True, "quantidade": 1}, 201)
        p("vantagem efeito", "POST", f"/api/v1/jogos/{jogo}/configuracoes/vantagens/{vantagem}/efeitos", {"tipoEfeito": "BONUS_ATRIBUTO", "atributoAlvoId": atributo, "valorPorNivel": 1}, 201)
        p("item efeito", "POST", f"{cfg}/itens/{ids['itens']}/efeitos", {"tipoEfeito": "BONUS_ATRIBUTO", "atributoAlvoId": atributo, "valorFixo": 1}, 201)
        p("item requisito", "POST", f"{cfg}/itens/{ids['itens']}/requisitos", {"tipo": "NIVEL", "valorMinimo": 1}, 201)
        p("vantagem pré-requisito", "POST", f"{cfg}/vantagens/{vantagem}/prerequisitos", {"tipo": "NIVEL", "valorMinimo": 1}, 201)
        p("raça ler com tudo", "GET", raca)
        p("classe ler com tudo", "GET", classe)
        p("vantagem ler com tudo", "GET", f"{cfg}/vantagens/{vantagem}")
        p("item ler com tudo", "GET", f"{cfg}/itens/{ids['itens']}")
    bloco("vínculos de raça, classe, vantagem e item", liga_raca_classe)

    def reordenar_e_excluir():
        g = ids["generos"]
        p("reordenar", "PUT", f"{cfg}/generos/reordenar?jogoId={jogo}", {"itens": [{"id": g, "ordemExibicao": 95}]}, (200, 204))
        p("excluir", "DELETE", f"{cfg}/generos/{g}", esperado=204)
        ids["generos"] = p("recadastrar nome excluído", "POST", f"{cfg}/generos", {**j, "nome": "Gênero Fumaça", "ordemExibicao": 90}, 201)["id"]
        p("siglas", "GET", f"/api/jogos/{jogo}/siglas")
        p("variáveis", "GET", f"/api/jogos/{jogo}/formulas/variaveis")
        f = p("fórmula", "POST", f"/api/jogos/{jogo}/formulas/preview", {"formula": "total*3/100", "tipo": "IMPETO", "valores": {"total": 100}})
        confere(f["resultado"] == 3.0, f"fórmula deu {f}")
    bloco("reordenar, excluir, recadastrar, siglas e fórmula", reordenar_e_excluir)

    def erros():
        p("validação 400", "POST", f"{cfg}/generos", {**j, "nome": ""}, 400)
        p("corpo ilegível 400", "POST", "/api/v1/jogos", {"nome": "x", "dataInicio": "ontem"}, 400)
        p("não encontrado 404", "GET", "/api/v1/fichas/999999", esperado=404)
        p("nome repetido 409", "POST", f"{cfg}/generos", {**j, "nome": "Gênero Fumaça", "ordemExibicao": 91}, 409)
    bloco("erros de validação", erros)

    ficha = {}

    def criar_ficha():
        corpo = {**j, "nome": "Personagem Fumaça", "racaId": ids["racas"], "classeId": ids["classes"],
                 "generoId": ids["generos"], "indoleId": ids["indoles"], "presencaId": ids["presencas"]}
        ficha["id"] = p("ficha criar", "POST", f"/api/v1/jogos/{jogo}/fichas", corpo, 201)["id"]
        f = f"/api/v1/fichas/{ficha['id']}"
        p("ficha mudar", "PUT", f, {"descricao": "mudada"})
        p("ficha atributos gravar", "PUT", f"{f}/atributos", [{"atributoConfigId": ids["atributos"], "base": 3}])
        p("ficha aptidões gravar", "PUT", f"{f}/aptidoes", [{"aptidaoConfigId": ids["aptidoes"], "base": 1}])
        p("ficha prévia", "POST", f"{f}/preview", {"atributoBase": {str(ids["atributos"]): 5}, "xp": 1000})
        p("ficha completar", "PUT", f"{f}/completar")
        p("ficha XP", "PUT", f"{f}/xp", {"xp": 5000, "motivo": "fumaça"})
        for parte in ("", "/resumo", "/atributos", "/aptidoes", "/estado-combate"):
            p(f"ficha ler{parte}", "GET", f + parte)
        p("fichas listar", "GET", f"/api/v1/jogos/{jogo}/fichas")
        p("fichas minhas", "GET", f"/api/v1/jogos/{jogo}/fichas/minhas")
        p("painel do jogo", "GET", f"/api/v1/jogos/{jogo}/dashboard")
    bloco("ficha com raça, classe e atributos, prévia e XP", criar_ficha)

    def vantagens():
        f = f"/api/v1/fichas/{ficha['id']}/vantagens"
        p("vantagens disponíveis", "GET", f"{f}/disponiveis")
        v = p("vantagem comprar", "POST", f, {"vantagemConfigId": ids["vantagens"]}, 201)
        p("vantagem subir", "PUT", f"{f}/{v['id']}")
        p("vantagens da ficha", "GET", f)
    bloco("vantagem na ficha", vantagens)

    def itens():
        f = f"/api/v1/fichas/{ficha['id']}/itens"
        item = p("item adicionar", "POST", f, {"itemConfigId": ids["itens"], "quantidade": 1, "forcarAdicao": True}, 201)["id"]
        p("item equipar", "PATCH", f"{f}/{item}/equipar")
        p("item desequipar", "PATCH", f"{f}/{item}/desequipar")
        custom = p("item próprio", "POST", f"{f}/customizado", {"nome": "Pedra", "raridadeId": ids["raridades-item"], "peso": 0.5}, 201)["id"]
        p("recusa 422", "POST", f"{f}/{custom}/durabilidade", {"decremento": 1}, 422)
        p("itens da ficha", "GET", f)
        p("item remover", "DELETE", f"{f}/{custom}", esperado=204)
    bloco("item na ficha e recusa 422", itens)

    def anotacoes():
        f = f"/api/v1/fichas/{ficha['id']}"
        pasta = p("pasta criar", "POST", f"{f}/anotacao-pastas", {"nome": "Pasta"}, 201)["id"]
        a = p("anotação criar", "POST", f"{f}/anotacoes", {"titulo": "Nota", "conteudo": "**texto**", "tipoAnotacao": "MESTRE", "pastaPaiId": pasta, "visivelParaJogador": True}, 201)["id"]
        p("anotação mudar", "PUT", f"{f}/anotacoes/{a}", {"titulo": "Nota 2"})
        p("anotações", "GET", f"{f}/anotacoes")
        p("pastas", "GET", f"{f}/anotacao-pastas")
        p("imagens", "GET", f"{f}/imagens")
    bloco("anotação e pasta", anotacoes)

    def prospeccao():
        f = f"/api/v1/fichas/{ficha['id']}/prospeccao"
        dado = {"dadoProspeccaoConfigId": ids["dados-prospeccao"]}
        p("prospecção conceder", "POST", f"{f}/conceder", {**dado, "quantidade": 2}, (200, 201))
        p("prospecção usar", "POST", f"{f}/usar", dado, (200, 201))
        usos = p("prospecção usos", "GET", f"{f}/usos")
        p("prospecção pendentes", "GET", f"/api/v1/jogos/{jogo}/prospeccao/pendentes")
        p("prospecção confirmar", "PATCH", f"{f}/usos/{primeiro(usos)['usoId' if 'usoId' in primeiro(usos) else 'id']}/confirmar")
        p("prospecção ler", "GET", f)
    bloco("prospecção", prospeccao)

    def sessao():
        f = f"/api/v1/fichas/{ficha['id']}"
        p("vida gravar", "PUT", f"{f}/vida", {"vidaAtual": 5, "essenciaAtual": 3})
        p("sessão dano", "POST", f"{f}/sessao/acoes", {"acoes": [{"id": "fumaca-dano-01", "tipo": "VIDA", "valor": -1}]})
        p("sessão essência", "POST", f"{f}/sessao/acoes", {"acoes": [{"id": "fumaca-ess-001", "tipo": "ESSENCIA", "valor": -1}]})
        p("sessão desfazer", "POST", f"{f}/sessao/acoes", {"acoes": [{"id": "fumaca-desf-01", "tipo": "DESFAZER", "alvo": "fumaca-ess-001"}]})
        p("sessão restaurar", "POST", f"{f}/sessao/acoes", {"acoes": [{"id": "fumaca-rest-01", "tipo": "RESTAURAR"}]})
        p("estado de combate", "GET", f"{f}/estado-combate")
        p("resetar estado", "POST", f"{f}/resetar-estado", esperado=(200, 204))
    bloco("ações da Sessão", sessao)

    def npc():
        npc_id = p("NPC criar", "POST", f"/api/v1/jogos/{jogo}/npcs", {"nome": "NPC Fumaça", "racaId": ids["racas"], "classeId": ids["classes"]}, 201)["id"]
        p("NPCs", "GET", f"/api/v1/jogos/{jogo}/npcs")
        p("NPC visibilidade", "PATCH", f"/api/v1/fichas/{npc_id}/visibilidade/global", {"visivelGlobalmente": True}, (200, 204))
        p("NPC visibilidade ler", "GET", f"/api/v1/fichas/{npc_id}/visibilidade")
        p("ficha duplicar", "POST", f"/api/v1/fichas/{ficha['id']}/duplicar", {"novoNome": "Cópia", "manterJogador": False}, 201)
        p("ficha status", "PUT", f"/api/v1/fichas/{ficha['id']}/status", {"status": "ATIVA"}, (200, 204))
    bloco("NPC e duplicar ficha", npc)

    def jogos():
        p("jogo mudar", "PUT", f"/api/v1/jogos/{jogo}", {"nome": "Jogo da fumaça", "descricao": "mudado"})
        for caminho in ("", "/meus", "/publicos", f"/{jogo}"):
            p(f"jogos ler{caminho and caminho.replace(str(jogo), '{id}')}", "GET", f"/api/v1/jogos{caminho}")
        antes = pico_de_memoria()
        p("jogo duplicar", "POST", f"/api/v1/jogos/{jogo}/duplicar", {"novoNome": "Jogo copiado"}, 201)
        exportado = p("config exportar", "GET", f"/api/v1/jogos/{jogo}/config/export")
        outro = p("jogo para importar", "POST", "/api/v1/jogos", {"nome": "Jogo importado"}, 201)["id"]
        p("config importar", "POST", f"/api/v1/jogos/{outro}/config/import", exportado, (200, 201, 204))
        anotar(f"- pico de memória antes de duplicar e importar um jogo: {antes:.0f} MiB; depois: {pico_de_memoria():.0f} MiB")
    bloco("duplicar jogo, exportar e importar", jogos)

    def jogadora():
        ela = Navegador()
        ela.entrar(JOGADOR)
        base = f"/api/v1/jogos/{jogo}/participantes"
        # conta nova nasce pendente: só entra em jogo depois de o administrador aprovar
        p("pendente não pede entrada", "POST", f"{base}/solicitar", esperado=403, quem=ela)
        sql(banco, "update usuarios set tipo_usuario='ADMIN' where email='teste@example.com'")
        dela_id = sql(banco, "select id from usuarios where email='jogador@example.com'").strip()
        p("admin aprova a conta", "PUT", f"/api/v1/admin/usuarios/{dela_id}/status", {"status": "ATIVO"})
        pedido = p("jogadora pede para entrar", "POST", f"{base}/solicitar", esperado=201, quem=ela)
        p("mestre aprova", "PUT", f"{base}/{pedido['id']}/aprovar")
        p("participantes", "GET", base)
        p("jogadora meu status", "GET", f"{base}/meu-status", quem=ela)
        dela = p("jogadora cria ficha", "POST", f"/api/v1/jogos/{jogo}/fichas", {**j, "nome": "Dela"}, 201, quem=ela)["id"]
        p("jogadora lê a própria ficha", "GET", f"/api/v1/fichas/{dela}", quem=ela)
        p("jogadora não muda configuração", "POST", f"{cfg}/generos", {**j, "nome": "Dela"}, 403, quem=ela)
        p("jogadora não lê ficha alheia", "GET", f"/api/v1/fichas/{ficha.get('id', 1)}", esperado=(403, 404), quem=ela)
        p("jogadora muda o nome", "PUT", "/api/v1/usuarios/me", {"nome": "Jogadora"}, quem=ela)
    bloco("jogadora: participação e permissões", jogadora)

    def administracao():
        sql(banco, "update usuarios set tipo_usuario='ADMIN' where email='teste@example.com'")
        p("admin usuários", "GET", "/api/v1/admin/usuarios?page=0&size=10")
    bloco("administração", administracao)

    return falhas, respostas

def pico_de_memoria():
    # o maior uso desde que o contêiner subiu, contado pelo próprio Linux
    return int(sh("docker", "exec", "api", "cat", "/sys/fs/cgroup/memory.peak")) / 2**20

def testar(nome, banco):
    sql("ficha", f"create database {banco}")
    anotar(f"\n## Imagem {nome}")
    anotar(f"- tamanho: {int(sh('docker', 'image', 'inspect', '-f', '{{.Size}}', f'api:{nome}')) / 1e6:.0f} MB")
    try:
        anotar(f"- primeira partida, banco vazio (cria o schema): {subir(f'api:{nome}', banco):.2f} s")
        guardar_log(nome, "primeira")
        tempos = []
        for i in range(1, 4):
            tempos.append(subir(f"api:{nome}", banco))
            guardar_log(nome, f"partida-{i}")
        anotar(f"- 3 partidas até o health: {', '.join(f'{t:.2f}' for t in tempos)} s (mediana {statistics.median(tempos):.2f} s)")
        spring = re.search(r"Started \S+ in ([\d.]+) seconds", sh("docker", "logs", "api"))
        if spring:
            anotar(f"- parte do Spring na última: {spring[1]} s")
        resultados, extra = fumaca(nome, banco)
        anotar("- memória depois da fumaça: " + sh("docker", "stats", "--no-stream", "--format", "{{.MemUsage}}", "api").strip())
        guardar_log(nome, "fumaca")
        anotar("\n| passo | resultado | detalhe |\n|---|---|---|")
        for situacao, titulo, detalhe in resultados:
            anotar(f"| {titulo} | {situacao} | {detalhe.replace('|', '/').replace(chr(10), ' ')} |")
        for bloco_, detalhe in extra.get("falhas", []):
            anotar(f"- **{bloco_}**: {detalhe}")
        RESPOSTAS[nome] = extra.get("respostas", {})
        with open(f"log/{nome}-respostas.json", "w") as f:
            json.dump(RESPOSTAS[nome], f, ensure_ascii=False, indent=1, sort_keys=True)
        todo = sh("docker", "logs", "api").splitlines()
        cinco = causas([l for l in todo if '"ERROR"' in l])
        if any('"ERROR"' in l for l in todo):
            anotar("Erros no log do servidor:\n```\n" + "\n".join(dict.fromkeys(cinco)) + "\n```")
        return all(r[0] == "ok" for r in resultados)
    except Exception as erro:
        guardar_log(nome, "falha")
        anotar(f"- **FALHOU**: {erro}")
        linhas = sh("docker", "logs", "api", check=False).splitlines()
        anotar("```\n" + "\n".join(causas(linhas)) + "\n```")
        return False
    finally:
        parar()

def schema(banco):
    colunas = sql(banco, "select 'coluna '||table_name||'.'||column_name||' '||udt_name||' '||is_nullable||' '||coalesce(character_maximum_length::text,'') from information_schema.columns where table_schema='public'")
    regras = sql(banco, "select 'regra '||conrelid::regclass||' '||conname||' '||pg_get_constraintdef(oid) from pg_constraint where connamespace='public'::regnamespace")
    indices = sql(banco, "select 'indice '||indexdef from pg_indexes where schemaname='public'")
    return {l.rstrip() for l in (colunas + "\n" + regras + "\n" + indices).splitlines()}

def comparavel(resposta):
    # os bônus de raça padrão nascem de um Map sem ordem: o id e a posição deles mudam a cada partida
    if isinstance(resposta, list):
        itens = [comparavel(v) for v in resposta]
        # raças com a mesma ordem de exibição saem do banco em qualquer ordem
        if itens and all(isinstance(i, dict) and "bonusAtributos" in i for i in itens):
            return sorted(itens, key=lambda r: json.dumps(r, sort_keys=True))
        return itens
    if isinstance(resposta, dict):
        limpo = {k: comparavel(v) for k, v in resposta.items()}
        if "bonusAtributos" in limpo:
            limpo["bonusAtributos"] = sorted(
                ({k: v for k, v in b.items() if k != "id"} for b in limpo["bonusAtributos"] or []),
                key=lambda b: json.dumps(b, sort_keys=True))
        # os bônus de cada classe são um HashSet na entidade: saem em qualquer ordem, também na JVM
        for chave in ("aptidaoBonus", "bonusConfig"):
            if isinstance(limpo.get(chave), list):
                limpo[chave] = sorted(limpo[chave], key=lambda b: json.dumps(b, sort_keys=True))
        return limpo
    return resposta

RESPOSTAS = {}
existe = {n: bool(sh("docker", "images", "-q", f"api:{n}").strip()) for n in ("jvm", "nativa")}
# sem as duas não há comparação de schema nem de respostas: não pode aprovar
if not all(existe.values()):
    anotar(f"**FALHOU**: falta a imagem {', '.join(f'api:{n}' for n, ha in existe.items() if not ha)}")
    raise SystemExit(1)
passou = {n: testar(n, f"banco_{n}") for n in ("jvm", "nativa")}
if len(passou) == 2:
    jvm, nativa = schema("banco_jvm"), schema("banco_nativa")
    anotar("\n## Schema criado pelas duas imagens")
    anotar("- igual" if jvm == nativa else "- **DIFERENTE**:\n```\n" + "\n".join(
        [f"só na JVM: {l}" for l in sorted(jvm - nativa)] + [f"só na nativa: {l}" for l in sorted(nativa - jvm)])[:6000] + "\n```")
    passou["schema"] = jvm == nativa
if len(RESPOSTAS) == 2:
    a, b = RESPOSTAS["jvm"], RESPOSTAS["nativa"]
    diferentes = [r for r in sorted(a.keys() | b.keys()) if comparavel(a.get(r)) != comparavel(b.get(r))]
    anotar("\n## Respostas das duas imagens")
    anotar("- iguais" if not diferentes else "- **diferentes em**: " + ", ".join(diferentes)[:3000])
    passou["respostas"] = not diferentes
raise SystemExit(0 if passou and all(passou.values()) else 1)
