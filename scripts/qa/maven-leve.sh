# Usado por um-teste.sh e testar.sh. maven_leve <comando...> preenche LEVE com as opcoes que deixam o teste leve.
maven_leve() {
  LEVE=()
  case " $* " in *" test "*) ;; *) return ;; esac
  # Cobertura (JaCoCo): classe 25% e suite 12% mais lentas. So em "verify", que confere o minimo, ou -Djacoco.skip=false.
  case " $* " in *" verify "*|*" install "*|*" package "*|*jacoco*) ;; *) LEVE+=(-Djacoco.skip=true) ;; esac
}
