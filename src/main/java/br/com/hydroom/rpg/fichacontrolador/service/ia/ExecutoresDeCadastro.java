package br.com.hydroom.rpg.fichacontrolador.service.ia;

import java.util.LinkedHashSet;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.*;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ExecutorSimples.Molde;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Um executor por tipo de cadastro. A vantagem, que tem efeitos e pré-requisitos, fica em {@link VantagemExecutor}. */
@Configuration
class ExecutoresDeCadastro {

    private static final Set<String> SO_DESCRICAO = Set.of("descricao");

    @Bean
    ExecutorDeCadastro atributoExecutor(ApoioDosExecutores apoio, AtributoConfiguracaoService servico,
                                        AtributoConfigMapper mapper) {
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.ATRIBUTO, AtributoExport.class,
                CreateAtributoRequest.class, mapper::toEntity, UpdateAtributoRequest.class, mapper::updateEntity,
                Set.of("descricao", "formulaImpeto", "descricaoImpeto"))) {

            // O PUT apaga os dois quando não vêm
            @Override
            protected void manterAusentes(AtributoConfig registro, Map<String, Object> dados) {
                if (!dados.containsKey("valorMinimo")) {
                    dados.put("valorMinimo", registro.getValorMinimo());
                }
                if (!dados.containsKey("valorMaximo")) {
                    dados.put("valorMaximo", registro.getValorMaximo());
                }
            }

            @Override
            protected void limpar(String campo, Map<String, Object> dados) {
                if (!campo.equals("valorMinimo") && !campo.equals("valorMaximo")) {
                    super.limpar(campo, dados);
                }
            }
        };
    }

    @Bean
    ExecutorDeCadastro tipoAptidaoExecutor(ApoioDosExecutores apoio, TipoAptidaoConfiguracaoService servico,
                                           TipoAptidaoMapper mapper) {
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.TIPO_APTIDAO, TipoAptidaoExport.class,
                CreateTipoAptidaoRequest.class, mapper::toEntity,
                UpdateTipoAptidaoRequest.class, mapper::updateEntity, SO_DESCRICAO));
    }

    @Bean
    ExecutorDeCadastro aptidaoExecutor(ApoioDosExecutores apoio, AptidaoConfiguracaoService servico,
                                       AptidaoConfigMapper mapper, TipoAptidaoConfiguracaoService tipos) {
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.APTIDAO, AptidaoExport.class,
                CreateAptidaoRequest.class, mapper::toEntity,
                UpdateAptidaoRequest.class, mapper::updateEntity, SO_DESCRICAO)) {

            /** As condições usam nomes no arquivo e ids no pedido: a proposta ainda não as grava. */
            @Override
            public Set<String> camposAceitos() {
                Set<String> campos = new LinkedHashSet<>(super.camposAceitos());
                campos.remove("requisitos");
                return campos;
            }

            @Override
            protected Map<String, String> trocarReferencias(Long jogoId, Map<String, Object> dados) {
                Object nome = dados.remove("tipoAptidaoNome");
                if (nome != null) {
                    dados.put("tipoAptidaoId",
                            apoio.id(TipoCadastroIa.TIPO_APTIDAO, jogoId, nome.toString(), "tipoAptidaoNome"));
                }
                return Map.of("tipoAptidaoId", "tipoAptidaoNome");
            }

            @Override
            protected void ligar(AptidaoConfig registro, Long jogoId, Map<String, Object> dados) {
                if (dados.get("tipoAptidaoId") instanceof Long tipo) {
                    registro.setTipoAptidao(tipos.buscarDoJogo(tipo, jogoId));
                }
            }
        };
    }

    @Bean
    ExecutorDeCadastro bonusExecutor(ApoioDosExecutores apoio, BonusConfiguracaoService servico, BonusConfigMapper mapper) {
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.BONUS, BonusExport.class,
                CreateBonusRequest.class, mapper::toEntity, UpdateBonusRequest.class, mapper::updateEntity,
                Set.of("descricao", "formulaBase")));
    }

    @Bean
    ExecutorDeCadastro generoExecutor(ApoioDosExecutores apoio, GeneroConfiguracaoService servico, GeneroConfigMapper mapper) {
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.GENERO, GeneroExport.class,
                CreateGeneroRequest.class, mapper::toEntity,
                UpdateGeneroRequest.class, mapper::updateEntity, SO_DESCRICAO));
    }

    @Bean
    ExecutorDeCadastro indoleExecutor(ApoioDosExecutores apoio, IndoleConfiguracaoService servico, IndoleConfigMapper mapper) {
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.INDOLE, IndoleExport.class,
                CreateIndoleRequest.class, mapper::toEntity,
                UpdateIndoleRequest.class, mapper::updateEntity, SO_DESCRICAO));
    }

    @Bean
    ExecutorDeCadastro presencaExecutor(ApoioDosExecutores apoio, PresencaConfiguracaoService servico,
                                        PresencaConfigMapper mapper) {
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.PRESENCA, PresencaExport.class,
                CreatePresencaRequest.class, mapper::toEntity,
                UpdatePresencaRequest.class, mapper::updateEntity, SO_DESCRICAO));
    }

    @Bean
    ExecutorDeCadastro raridadeExecutor(ApoioDosExecutores apoio, RaridadeItemConfigService servico,
                                        RaridadeItemConfigMapper mapper) {
        Set<String> bonus = Set.of("bonusAtributoMin", "bonusAtributoMax", "bonusDerivadoMin", "bonusDerivadoMax");
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.RARIDADE, RaridadeExport.class,
                RaridadeItemConfigRequest.class, mapper::toEntity,
                RaridadeItemConfigUpdateRequest.class, mapper::updateEntity, SO_DESCRICAO)) {

            // O PUT apaga os quatro quando não vêm
            @Override
            protected void manterAusentes(RaridadeItemConfig registro, Map<String, Object> dados) {
                dados.putIfAbsent("bonusAtributoMin", registro.getBonusAtributoMin());
                dados.putIfAbsent("bonusAtributoMax", registro.getBonusAtributoMax());
                dados.putIfAbsent("bonusDerivadoMin", registro.getBonusDerivadoMin());
                dados.putIfAbsent("bonusDerivadoMax", registro.getBonusDerivadoMax());
            }

            @Override
            protected void limpar(String campo, Map<String, Object> dados) {
                if (!bonus.contains(campo)) {
                    super.limpar(campo, dados);
                }
            }
        };
    }

    @Bean
    ExecutorDeCadastro tipoItemExecutor(ApoioDosExecutores apoio, TipoItemConfigService servico,
                                        TipoItemConfigMapper mapper) {
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.TIPO_ITEM, TipoItemExport.class,
                TipoItemConfigRequest.class, mapper::toEntity,
                TipoItemConfigUpdateRequest.class, mapper::updateEntity, SO_DESCRICAO)) {

            @Override
            protected void manterAusentes(TipoItemConfig registro, Map<String, Object> dados) {
                dados.putIfAbsent("subcategoria", registro.getSubcategoria());
            }

            @Override
            protected void limpar(String campo, Map<String, Object> dados) {
                if (!campo.equals("subcategoria")) {
                    super.limpar(campo, dados);
                }
            }
        };
    }

    @Bean
    ExecutorDeCadastro habilidadeExecutor(ApoioDosExecutores apoio, HabilidadeConfigService servico,
                                          HabilidadeConfigMapper mapper, PartesDoJogoService partes) {
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.HABILIDADE, HabilidadeExport.class,
                HabilidadeConfigRequest.class, mapper::toEntity,
                HabilidadeConfigUpdateRequest.class, mapper::updateEntity, Set.of("descricao", "danoEfeito"))) {

            @Override
            public Efeito criar(Long jogoId, String nome, Map<String, Object> campos) {
                partes.exigir(jogoId, ParteDoJogo.HABILIDADES);
                return super.criar(jogoId, nome, campos);
            }

            @Override
            public Efeito alterar(Long jogoId, String nome, Map<String, Object> campos) {
                partes.exigir(jogoId, ParteDoJogo.HABILIDADES);
                return super.alterar(jogoId, nome, campos);
            }

            @Override
            protected Map<String, String> trocarReferencias(Long jogoId, Map<String, Object> dados) {
                if (dados.remove("classes") instanceof Object classes) {
                    if (!(classes instanceof List<?> nomes)) {
                        throw new CampoRecusadoException("classes", "Mande uma lista de nomes de classe",
                                "Use [\"Nome da classe\"], ou [] para qualquer classe");
                    }
                    dados.put("classeIds", nomes.stream()
                            .map(n -> apoio.id(TipoCadastroIa.CLASSE, jogoId, String.valueOf(n), "classes"))
                            .toList());
                }
                if (dados.remove("evoluiDe") instanceof Object anterior) {
                    dados.put("evoluiDeId",
                            apoio.id(TipoCadastroIa.HABILIDADE, jogoId, anterior.toString(), "evoluiDe"));
                }
                return Map.of("classeIds", "classes", "evoluiDeId", "evoluiDe");
            }

            @Override
            protected void manterAusentes(HabilidadeConfig registro, Map<String, Object> dados) {
                dados.putIfAbsent("custoEssencia", registro.getCustoEssencia());
            }

            @Override
            protected void limpar(String campo, Map<String, Object> dados) {
                switch (campo) {
                    case "custoEssencia" -> { }
                    case "classes" -> dados.put("classeIds", List.of());
                    case "nivelMinimo" -> dados.put("nivelMinimo", 0);
                    case "evoluiDe" -> dados.put("evoluiDeId", 0);
                    default -> super.limpar(campo, dados);
                }
            }

            @Override
            protected void ligar(HabilidadeConfig registro, Long jogoId, Map<String, Object> dados) {
                var pedido = apoio.pedido(HabilidadeConfigUpdateRequest.class, new LinkedHashMap<>(dados),
                        Map.of("classeIds", "classes", "evoluiDeId", "evoluiDe"), "");
                servico.ligar(registro, jogoId, pedido.classeIds(), pedido.nivelMinimo(), pedido.evoluiDeId());
            }
        };
    }

    @Bean
    ExecutorDeCadastro categoriaVantagemExecutor(ApoioDosExecutores apoio, CategoriaVantagemService servico,
                                                 CategoriaVantagemMapper mapper) {
        return new ExecutorSimples<>(apoio, servico, new Molde<>(TipoCadastroIa.CATEGORIA_VANTAGEM,
                CategoriaVantagemExport.class, CreateCategoriaVantagemRequest.class, mapper::toEntity,
                UpdateCategoriaVantagemRequest.class, mapper::updateEntity, Set.of("descricao", "cor")));
    }
}
