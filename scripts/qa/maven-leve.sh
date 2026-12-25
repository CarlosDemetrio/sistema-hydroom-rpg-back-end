# Usado por um-teste.sh e testar.sh. maven_leve <comando...> preenche LEVE com as opcoes que deixam o teste leve.
maven_leve() {
  LEVE=()
  case " $* " in *" test "*) ;; *) return ;; esac
  # Cobertura (JaCoCo): classe 25% e suite 12% mais lentas. So em "verify", que confere o minimo, ou -Djacoco.skip=false.
  case " $* " in *" verify "*|*" install "*|*" package "*|*jacoco*) ;; *) LEVE+=(-Djacoco.skip=true) ;; esac
  # Ate 3 classes: compilacao simples da JVM, com o mesmo tempo e metade da memoria e do processador. Na suite seria pior.
  case " $* " in *-Dtestes.jvm*) return ;; esac
  local a n=0
  for a in "$@"; do
    case "$a" in -Dtest=*) n=$(tr ',' '\n' <<<"${a#-Dtest=}" | sed 's/[$#].*//' | sort -u | awk '/[*]/{n+=9} {n++} END{print n+0}') ;; esac
  done
  if [ "$n" -ge 1 ] && [ "$n" -le 3 ]; then LEVE+=(-Dtestes.jvm=-XX:TieredStopAtLevel=1); fi
}
