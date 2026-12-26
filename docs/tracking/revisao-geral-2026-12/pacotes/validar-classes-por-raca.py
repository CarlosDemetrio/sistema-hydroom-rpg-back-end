#!/usr/bin/env python3
"""Confere classes-por-raca.json e habilidades-por-raca.json. Uso: validar-classes-por-raca.py <raiz do servidor>"""
import json,re,sys,collections,os
S=sys.argv[1].rstrip('/')+'/src/main/'; D=S+'java/br/com/hydroom/rpg/fichacontrolador/config/defaults/'
A=os.path.dirname(os.path.abspath(__file__))+'/'
ler=lambda n:open(D+n).read(); js=lambda p:json.load(open(p))
comuns=js(A+'habilidades-por-classe.json')['habilidades']; hs=js(A+'habilidades-por-raca.json')['habilidades']
arq=js(A+'classes-por-raca.json'); cls=arq['classes']
itens={i['nome'] for i in js(A+'itens-padrao-novo.json')['itens']}&{i['nome'] for i in js(S+'resources/defaults/itens-padrao.json')['itens']}
bonus=re.findall(r'BonusConfigDTO\.of\("([^"]+)"',ler('DefaultBonusProvider.java'))
apt=[re.sub(r'\\u(....)',lambda m:chr(int(m[1],16)),a) for a in re.findall(r'AptidaoConfigDTO\.of\("([^"]+)"',ler('DefaultAptidoesProvider.java'))]
vv=ler('DefaultVantagensProvider.java'); vant={n:s for s,n in re.findall(r'(?:vantagem|titulo)\("(\w+)",\s*"([^"]+)"',vv)}
cond=re.findall(r'new Condicao\("([^"]+)"',ler('DefaultCondicoesProvider.java'))
racas=re.findall(r'RacaConfigDTO\.of\(\s*"([^"]+)"',ler('DefaultRacasProvider.java'))
velhas=re.findall(r'ClasseConfigDTO\.of\(\s*"([^"]+)"',ler('DefaultClassesProvider.java'))
badalares=re.findall(r'BadalarConfigDTO\("([^"]+)"',ler('DefaultBadalaresProvider.java'))
erros=[]; e=erros.append
assert len(bonus)==9 and len(apt)==24 and len(racas)==6 and len(velhas)==12 and len(vant)>60, 'leitura do servidor falhou'
NIV=[1,3,5,8,11,14,17,20,23,26,29,32,35]
perfis={tuple(h['custoEssencia'] for h in comuns if h['classes']==[c]) for c in velhas}
# teto: média do dado, por tipo (arma conta 6), até cada nível, entre as comuns de mesmo custo
def valores(t):
    r=collections.Counter()
    for p in re.split(r', | e (?=[+\d-])',t):
        d=sum(int(a)*(int(b)+1)/2 for a,b in re.findall(r'(\d+)d(\d+)',p))
        if 'ano da arma' in p: d+=6
        m=re.match(r'(?:Até )?(\d) (?:golpes|ataques|flechas|socos)',p.strip())
        if m: d*=int(m[1])
        elif re.search(r'(golpes|ataques|flechas) ',t) and re.match(r'dano da arma',p): d*=int(re.search(r'(\d) (?:golpes|ataques|flechas)',t)[1])
        k='cura' if 'ecupera' in p else 'reduz' if re.search('Reduz|perde|recebido',p) else 'soma' if p.strip().startswith('+') and 'd' in p else 'dano'
        if d: r[k]=max(r[k],d)
        f=re.search(r'\+(\d+) (?:em|no)',p)
        if f: r['bônus']=max(r['bônus'],int(f[1]))
    return r
perfil=lambda c,l:tuple(h['custoEssencia'] for h in l if h['classes']==[c])
teto=collections.defaultdict(lambda:collections.Counter())
for h in comuns:
    for n in NIV:
        if n>=h['nivelMinimo']:
            for k,v in valores(h['danoEfeito']).items(): teto[perfil(h['classes'][0],comuns),n][k]=max(teto[perfil(h['classes'][0],comuns),n][k],v)
for n,q in collections.Counter([h['nome'].lower() for h in hs+comuns]+[c['nome'].lower() for c in cls]+[c.lower() for c in velhas]+[v.lower() for v in vant]+[i.lower() for i in itens]+[b.lower() for b in badalares]).items():
    if q>1: e('nome repetido: '+n)
por={h['nome']:h for h in hs}; nc=[c['nome'] for c in cls]
for h in hs:
    n=h['nome']; c=h['classes'][0]
    if c not in nc: e(f'{n}: classe {c} não existe')
    vistos={n}; a=h
    while a['evoluiDe']:
        p=por.get(a['evoluiDe'])
        if not p: e(n+': evolui de inexistente'); break
        if p['nome'] in vistos: e(n+': ciclo'); break
        if p['nivelMinimo']>=a['nivelMinimo'] or p['classes']!=a['classes']: e(n+': degrau fora de ordem')
        vistos.add(p['nome']); a=p
    if len(n)>100 or len(h['descricao'])>1000 or len(h['danoEfeito'])>500: e(n+': texto longo')
    if h['descricao'].count('\n')!=1: e(n+': falta a linha de jogada'); continue
    txt,det=h['descricao'].split('\n')
    if not det.startswith('Jogada: ') or '· Alcance: ' not in det: e(n+': falta jogada ou alcance')
    if len(re.findall(r'[.!?](?:\s|$)',txt))>4: e(n+': mais de 4 frases')
    ok=bonus+apt+cond+racas+['Vigor','Reação','Mestre','Jogada','Força','Atlas']
    for t in re.findall(r'(?<=[a-zç,ãéêíóú] )([A-ZÁÉÍÓÚ][\wçãõáéíóúê]+)',txt+' '+h['danoEfeito']+' '+' '.join(re.findall(r'Jogada: ([^·]+)',det))):
        if not any(t in o or t.rstrip('s') in o or (len(t)>5 and t[:-2] in o) for o in ok): e(f'{n}: termo "{t}"')
    for r in racas:
        if r in txt and r!=next(k for k in cls if k['nome']==c)['racas'][0]: e(f'{n}: cita a raça {r}; o contraponto é pelo que o alvo faz')
    for k,v in valores(h['danoEfeito']).items():
        t=teto[perfil(c,hs),h['nivelMinimo']][k]
        if v>t: e(f"{n} (nível {h['nivelMinimo']}): {k} {v} acima do teto {t} [{h['danoEfeito']}]")
kitbase={'Mochila','Saco de Dormir','Pederneira','Cantil','Ração de Viagem','Tocha'}
for c in cls:
    n=c['nome']; l=[h for h in hs if h['classes']==[n]]
    if [h['nivelMinimo'] for h in l]!=NIV: e(n+': níveis fora do molde')
    if perfil(n,hs) not in perfis: e(n+': custos diferentes dos das comuns')
    if len([h for h in l if not h['evoluiDe']])!=4: e(n+': não tem 3 linhas e uma final')
    if len(c['descricao'])>2000: e(f"{n}: descrição com {len(c['descricao'])}")
    if len(c['racas'])!=1 or c['racas'][0] not in racas: e(n+': raça')
    if sum(b['valorPorNivel'] for b in c['bonus'])!=5 or len(c['bonus'])!=3 or max(b['valorPorNivel'] for b in c['bonus'])>3: e(n+': bônus fora da força das comuns')
    for b in c['bonus']:
        if b['bonus'] not in bonus: e(f"{n}: bônus {b['bonus']}")
    if not 9<=sum(a['bonus'] for a in c['aptidoes'])<=13 or max(a['bonus'] for a in c['aptidoes'])>4: e(n+': aptidões fora da força das comuns')
    for a in c['aptidoes']:
        if a['aptidao'] not in apt: e(f"{n}: aptidão {a['aptidao']}")
    if not 2<=sum(v['nivel'] for v in c['vantagens'])<=4: e(n+': vantagens iniciais')
    for v in c['vantagens']:
        if v['nome'] not in vant or v['sigla']!=vant.get(v['nome']): e(f"{n}: vantagem {v['nome']} {v['sigla']}")
    p=c['pontos']
    if (len(p['niveis']),p['pontosAtributo'],p['pontosVantagem']) not in {(35,1,0),(35,0,1),(7,1,0)}: e(n+': pontos')
    todos=[i['item'] for i in c['kit']['fixos']+sum(c['kit']['grupos'],[])]
    for i in todos:
        if i not in itens: e(f'{n}: item {i}')
    if not kitbase<=set(todos): e(n+': kit sem o básico')
campos=set(comuns[0])
for h in hs:
    if set(h)!=campos: e(h['nome']+': campos diferentes dos das comuns')
print('\n'.join(erros) or f'OK: {len(cls)} classes, {len(hs)} habilidades'); sys.exit(bool(erros))
