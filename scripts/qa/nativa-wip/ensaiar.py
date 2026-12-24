import sys
S, JAR, repo = sys.argv[1:4]
s = open(repo + "/scripts/qa/fumaca-imagem.py").read()
def troca(a, b):
    global s; assert a in s, a; s = s.replace(a, b)
troca('BASE = "http://127.0.0.1:8081"', 'BASE = "http://127.0.0.1:18137"')
troca('sh("psql", "-h", "127.0.0.1", "-U", "ficha"', 'sh("docker", "exec", "fagulha-pg", "psql", "-U", "ficha"')
troca('"--network", "host"', f'"--network", "fagulha-net", "-p", "127.0.0.1:18137:8081", "-v", "{JAR}:/app/app.jar:ro"')
troca('127.0.0.1:5432', 'fagulha-pg:5432')
troca('http://127.0.0.1:9999/token', 'http://host.docker.internal:9999/token')
troca('http://127.0.0.1:9999/userinfo', 'http://host.docker.internal:9999/userinfo')
s = s.replace('"api"', '"fagulha-app"').replace("api:{", "fagulha-ensaio:{")
open(S + "/ensaio2/fumaca.py", "w").write(s)
