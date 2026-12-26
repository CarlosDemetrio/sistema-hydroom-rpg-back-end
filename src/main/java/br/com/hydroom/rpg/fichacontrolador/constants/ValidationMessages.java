package br.com.hydroom.rpg.fichacontrolador.constants;

/**
 * Mensagens de validação padronizadas para uso em todo o sistema.
 * Centralizadas para facilitar manutenção e internacionalização futura.
 */
public final class ValidationMessages {

    private ValidationMessages() {
        throw new UnsupportedOperationException("Classe de constantes não pode ser instanciada");
    }

    // ===== MENSAGENS GENÉRICAS =====
    public static final String CAMPO_OBRIGATORIO = "Este campo é obrigatório";
    public static final String CAMPO_INVALIDO = "Campo inválido";

    // ===== USUÁRIO =====
    public static final class Usuario {
        public static final String EMAIL_OBRIGATORIO = "Email é obrigatório";
        public static final String EMAIL_INVALIDO = "Email deve ser válido";
        public static final String EMAIL_TAMANHO = "Email deve ter no máximo 255 caracteres";

        public static final String NOME_OBRIGATORIO = "Nome é obrigatório";
        public static final String NOME_TAMANHO = "Nome deve ter entre 2 e 100 caracteres";

        public static final String IMAGEM_URL_TAMANHO = "URL da imagem deve ter no máximo 500 caracteres";

        public static final String PROVIDER_OBRIGATORIO = "Provider é obrigatório";
        public static final String PROVIDER_TAMANHO = "Provider deve ter no máximo 50 caracteres";

        public static final String PROVIDER_ID_OBRIGATORIO = "Provider ID é obrigatório";
        public static final String PROVIDER_ID_TAMANHO = "Provider ID deve ter no máximo 255 caracteres";

        private Usuario() {}
    }

    // ===== FICHA =====
    public static final class Ficha {
        public static final String XP_OBRIGATORIO = "XP é obrigatório";
        public static final String XP_ZERO = "A correção de XP não pode ser zero";
        public static final String MOTIVO_OBRIGATORIO = "Motivo é obrigatório";
        public static final String MOTIVO_TAMANHO = "Motivo deve ter no máximo 500 caracteres";
        public static final String XP_NEGATIVO = "O XP da ficha ficaria abaixo de zero";
        public static final String XP_DE_FICHA_ENCERRADA = "Não se corrige o XP de ficha morta ou abandonada";
        public static final String XP_JA_CORRIGIDO = "Este lançamento já foi corrigido";
        public static final String XP_CORRECAO_DE_CORRECAO = "Uma correção não se corrige: lance outra";

        public static final String JOGO_OBRIGATORIO = "Jogo é obrigatório";
        public static final String USUARIO_OBRIGATORIO = "Usuário é obrigatório";

        public static final String NOME_OBRIGATORIO = "Nome do personagem é obrigatório";
        public static final String NOME_TAMANHO = "Nome deve ter entre 3 e 100 caracteres";

        public static final String JOGADOR_NOME_TAMANHO = "Nome do jogador deve ter no máximo 100 caracteres";
        public static final String TITULO_TAMANHO = "Título heroico deve ter no máximo 200 caracteres";
        public static final String INSOLITUS_TAMANHO = "Insolitus deve ter no máximo 200 caracteres";
        public static final String ORIGEM_TAMANHO = "Origem deve ter no máximo 200 caracteres";
        public static final String GENERO_TAMANHO = "Gênero deve ter no máximo 20 caracteres";
        public static final String ARQUETIPO_TAMANHO = "Arquétipo de referência deve ter no máximo 200 caracteres";

        public static final String IDADE_MINIMA = "Idade mínima é 0";
        public static final String IDADE_MAXIMA = "Idade máxima é 9999";
        public static final String ALTURA_MINIMA = "Altura mínima é 0 cm";
        public static final String ALTURA_MAXIMA = "Altura máxima é 999 cm";
        public static final String PESO_MINIMO = "Peso mínimo é 0 kg";
        public static final String PESO_MAXIMO = "Peso máximo é 999.99 kg";
        public static final String COR_CABELO_TAMANHO = "Cor do cabelo deve ter no máximo 50 caracteres";
        public static final String TAMANHO_CABELO_TAMANHO = "Tamanho do cabelo deve ter no máximo 50 caracteres";
        public static final String COR_OLHOS_TAMANHO = "Cor dos olhos deve ter no máximo 50 caracteres";

        public static final String NIVEL_OBRIGATORIO = "Nível é obrigatório";
        public static final String NIVEL_MINIMO = "Nível mínimo é 1";
        public static final String NIVEL_MAXIMO = "Nível máximo é 99";

        public static final String EXPERIENCIA_OBRIGATORIA = "Experiência é obrigatória";
        public static final String EXPERIENCIA_MINIMA = "Experiência mínima é 0";

        public static final String RENASCIMENTOS_MINIMO = "Renascimentos mínimo é 0";

        private Ficha() {}
    }

    // ===== ATRIBUTOS RPG =====
    public static final class Atributos {
        public static final String FORCA_MINIMO = "Força mínima é 1";
        public static final String FORCA_MAXIMO = "Força máxima é 20";

        public static final String DESTREZA_MINIMO = "Destreza mínima é 1";
        public static final String DESTREZA_MAXIMO = "Destreza máxima é 20";

        public static final String CONSTITUICAO_MINIMO = "Constituição mínima é 1";
        public static final String CONSTITUICAO_MAXIMO = "Constituição máxima é 20";

        public static final String INTELIGENCIA_MINIMO = "Inteligência mínima é 1";
        public static final String INTELIGENCIA_MAXIMO = "Inteligência máxima é 20";

        public static final String SABEDORIA_MINIMO = "Sabedoria mínima é 1";
        public static final String SABEDORIA_MAXIMO = "Sabedoria máxima é 20";

        public static final String CARISMA_MINIMO = "Carisma mínimo é 1";
        public static final String CARISMA_MAXIMO = "Carisma máximo é 20";

        public static final String ATRIBUTO_FORA_RANGE = "%s deve estar entre 1 e 20, valor recebido: %d";

        private Atributos() {}
    }

    // ===== JOGO =====
    public static final class Jogo {
        public static final String NOME_OBRIGATORIO = "Nome do jogo é obrigatório";
        public static final String NOME_TAMANHO = "Nome deve ter entre 3 e 200 caracteres";

        public static final String DESCRICAO_TAMANHO = "Descrição deve ter no máximo 5000 caracteres";

        public static final String MESTRE_OBRIGATORIO = "Mestre é obrigatório";

        public static final String IMAGEM_URL_TAMANHO = "URL da imagem deve ter no máximo 2000 caracteres";

        private Jogo() {}
    }

    // ===== MURAL DO GRUPO =====
    public static final class Mural {
        public static final String TITULO_OBRIGATORIO = "Título do aviso é obrigatório";
        public static final String TITULO_TAMANHO = "Título deve ter no máximo 200 caracteres";
        public static final String CONTEUDO_OBRIGATORIO = "Texto do aviso é obrigatório";
        public static final String CONTEUDO_TAMANHO = "Texto deve ter no máximo 20.000 caracteres";
        public static final String CHEIO = "O mural já tem 200 avisos. Apague um antigo para publicar.";

        private Mural() {}
    }

    // ===== CLASSE PERSONAGEM =====
    public static final class ClassePersonagem {
        public static final String NOME_OBRIGATORIO = "Nome da classe é obrigatório";
        public static final String NOME_TAMANHO = "Nome deve ter entre 2 e 100 caracteres";

        public static final String DESCRICAO_TAMANHO = "Descrição deve ter no máximo 2000 caracteres";

        public static final String JOGO_OBRIGATORIO = "Jogo é obrigatório";

        private ClassePersonagem() {}
    }

    // ===== RAÇA =====
    public static final class Raca {
        public static final String NOME_OBRIGATORIO = "Nome da raça é obrigatório";
        public static final String NOME_TAMANHO = "Nome deve ter entre 2 e 100 caracteres";

        public static final String DESCRICAO_TAMANHO = "Descrição deve ter no máximo 2000 caracteres";

        public static final String JOGO_OBRIGATORIO = "Jogo é obrigatório";

        private Raca() {}
    }

    // ===== FICHA ATRIBUTO =====
    public static final class FichaAtributo {
        public static final String FICHA_OBRIGATORIA = "Ficha é obrigatória";
        public static final String ATRIBUTO_CONFIG_OBRIGATORIO = "Configuração de atributo é obrigatória";

        private FichaAtributo() {}
    }

    // ===== FICHA APTIDAO =====
    public static final class FichaAptidao {
        public static final String FICHA_OBRIGATORIA = "Ficha é obrigatória";
        public static final String APTIDAO_CONFIG_OBRIGATORIA = "Configuração de aptidão é obrigatória";

        private FichaAptidao() {}
    }

    // ===== FICHA BONUS =====
    public static final class FichaBonus {
        public static final String FICHA_OBRIGATORIA = "Ficha é obrigatória";
        public static final String BONUS_CONFIG_OBRIGATORIO = "Configuração de bônus é obrigatória";

        private FichaBonus() {}
    }

    // ===== FICHA VIDA =====
    public static final class FichaVida {
        public static final String FICHA_OBRIGATORIA = "Ficha é obrigatória";

        private FichaVida() {}
    }

    // ===== FICHA VIDA MEMBRO =====
    public static final class FichaVidaMembro {
        public static final String FICHA_OBRIGATORIA = "Ficha é obrigatória";
        public static final String MEMBRO_CONFIG_OBRIGATORIO = "Configuração de membro do corpo é obrigatória";
        public static final String DANO_MINIMO = "Dano recebido não pode ser negativo";

        private FichaVidaMembro() {}
    }

    // ===== FICHA ESSENCIA =====
    public static final class FichaEssencia {
        public static final String FICHA_OBRIGATORIA = "Ficha é obrigatória";
        public static final String GASTO_MINIMO = "Gasto de essência não pode ser negativo";

        private FichaEssencia() {}
    }

    // ===== FICHA AMEACA =====
    public static final class FichaAmeaca {
        public static final String FICHA_OBRIGATORIA = "Ficha é obrigatória";
        public static final String ITENS_MINIMO = "Valor de itens não pode ser negativo";
        public static final String TITULOS_MINIMO = "Valor de títulos não pode ser negativo";

        private FichaAmeaca() {}
    }

    // ===== FICHA VANTAGEM =====
    public static final class FichaVantagem {
        public static final String FICHA_OBRIGATORIA = "Ficha é obrigatória";
        public static final String VANTAGEM_CONFIG_OBRIGATORIA = "Configuração de vantagem é obrigatória";
        public static final String NIVEL_MINIMO = "Nível da vantagem deve ser no mínimo 1";
        public static final String CUSTO_MINIMO = "Custo pago não pode ser negativo";

        private FichaVantagem() {}
    }

    // ===== FICHA PROSPECCAO =====
    public static final class FichaProspeccao {
        public static final String FICHA_OBRIGATORIA = "Ficha é obrigatória";
        public static final String DADO_CONFIG_OBRIGATORIO = "Configuração de dado de prospecção é obrigatória";
        public static final String QUANTIDADE_MINIMA = "Quantidade não pode ser negativa";

        private FichaProspeccao() {}
    }

    // ===== AUTENTICAÇÃO E SEGURANÇA =====
    public static final class Seguranca {
        public static final String NAO_AUTENTICADO = "Usuário não autenticado";
        public static final String ACESSO_NEGADO = "Acesso negado";
        public static final String SESSAO_EXPIRADA = "Sessão expirada";
        public static final String TOKEN_INVALIDO = "Token inválido";
        public static final String PERMISSAO_INSUFICIENTE = "Você não tem permissão para realizar esta ação";
        public static final String APENAS_MESTRE = "Apenas mestres podem realizar esta ação";

        private Seguranca() {}
    }

    // ===== ATRIBUTO CONFIG =====
    public static final class AtributoConfig {
        public static final String FORMULA_IMPETO_SINTAXE_INVALIDA = "Fórmula de ímpeto com sintaxe inválida";
        public static final String FORMULA_IMPETO_VARIAVEIS_INVALIDAS =
            "Fórmula de ímpeto usa variáveis não permitidas: %s. Permitida: total";

        private AtributoConfig() {}
    }

    // ===== BONUS CONFIG =====
    public static final class BonusConfig {
        public static final String FORMULA_BASE_SINTAXE_INVALIDA = "Fórmula base com sintaxe inválida";
        public static final String FORMULA_BASE_VARIAVEIS_INVALIDAS =
            "Fórmula base usa variáveis não registradas no jogo: %s";

        private BonusConfig() {}
    }

    // ===== VANTAGEM CONFIG =====
    public static final class VantagemConfig {
        public static final String FORMULA_CUSTO_SINTAXE_INVALIDA = "Fórmula de custo com sintaxe inválida";
        public static final String FORMULA_CUSTO_VARIAVEIS_INVALIDAS =
            "Fórmula de custo usa variáveis inválidas: %s. Permitidas: custo_base, nivel_vantagem, nivel";

        private VantagemConfig() {}
    }

    // ===== CLASSE BONUS =====
    public static final class ClasseBonus {
        public static final String JA_EXISTE =
            "Este bônus já está registrado para esta classe.";

        private ClasseBonus() {}
    }

    // ===== CLASSE APTIDAO BONUS =====
    public static final class ClasseAptidaoBonus {
        public static final String JA_EXISTE =
            "Este bônus de aptidão já está registrado para esta classe.";

        private ClasseAptidaoBonus() {}
    }

    // ===== RACA CLASSE PERMITIDA =====
    public static final class RacaClassePermitida {
        public static final String JA_EXISTE =
            "Esta classe já é permitida para esta raça.";

        private RacaClassePermitida() {}
    }

    // ===== RACA BONUS ATRIBUTO =====
    public static final class RacaBonusAtributo {
        public static final String JA_EXISTE =
            "Este bônus de atributo já está registrado para esta raça.";

        private RacaBonusAtributo() {}
    }

    // ===== VANTAGEM PRÉ-REQUISITO =====
    public static final class VantagemPreRequisito {
        public static final String AUTO_REFERENCIA =
            "Uma vantagem não pode ser pré-requisito de si mesma.";
        public static final String CICLO_DETECTADO =
            "Adicionar este pré-requisito criaria uma dependência circular entre vantagens.";
        public static final String JA_EXISTE =
            "Este pré-requisito já está registrado para esta vantagem.";
        public static final String JOGOS_DIFERENTES =
            "O pré-requisito deve pertencer ao mesmo jogo da vantagem.";

        private VantagemPreRequisito() {}
    }

    // ===== SIGLAS =====
    public static final class Sigla {
        public static final String SIGLA_JA_EM_USO =
            "Sigla '%s' já está em uso em %s neste jogo. Siglas devem ser únicas por jogo.";

        private Sigla() {}
    }

    // ===== ERROS GERAIS =====
    public static final class Erro {
        public static final String INTERNO = "Erro interno do servidor";
        public static final String NAO_ENCONTRADO = "Recurso não encontrado";
        public static final String JA_EXISTE = "Este recurso já existe";
        public static final String OPERACAO_INVALIDA = "Operação inválida";
        public static final String DADOS_INVALIDOS = "Dados inválidos";
        public static final String CONFLITO = "Conflito ao processar requisição";
        public static final String INTEGRIDADE_DADOS = "Violação de integridade dos dados";
        public static final String CHOQUE_DE_MUDANCAS = "Outra mudança aconteceu ao mesmo tempo. Tente de novo.";

        private Erro() {}
    }

    // ===== VALIDAÇÕES DE FORMATO =====
    public static final class Formato {
        public static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        public static final String NOME_PERSONAGEM_REGEX = "^[a-zA-ZÀ-ÿ0-9\\s'-]+$";
        public static final String TELEFONE_REGEX = "^\\+?[1-9]\\d{1,14}$";
        public static final String URL_REGEX = "^(https?|ftp)://[^\\s/$.?#].[^\\s]*$";

        private Formato() {}
    }

    // ===== LIMITES DE TAMANHO =====
    public static final class Limites {
        // Usuário
        public static final int USUARIO_EMAIL_MAX = 255;
        public static final int USUARIO_NOME_MIN = 2;
        public static final int USUARIO_NOME_MAX = 100;
        public static final int USUARIO_IMAGEM_URL_MAX = 500;
        public static final int USUARIO_PROVIDER_MAX = 50;
        public static final int USUARIO_PROVIDER_ID_MAX = 255;

        // Ficha
        public static final int FICHA_NOME_MIN = 3;
        public static final int FICHA_NOME_MAX = 100;
        public static final int FICHA_TITULO_MAX = 200;
        public static final int FICHA_INSOLITUS_MAX = 200;
        public static final int FICHA_ORIGEM_MAX = 200;
        public static final int FICHA_GENERO_MAX = 20;
        public static final int FICHA_ARQUETIPO_MAX = 200;
        public static final int FICHA_COR_MAX = 50;
        public static final int FICHA_JOGADOR_NOME_MAX = 100;
        public static final int FICHA_CLASSE_MAX = 50;
        public static final int FICHA_RACA_MAX = 50;
        public static final int FICHA_HISTORIA_MAX = 2000;
        public static final int FICHA_NIVEL_MIN = 1;
        public static final int FICHA_NIVEL_MAX = 20;

        // Atributos RPG
        public static final int ATRIBUTO_MIN = 1;
        public static final int ATRIBUTO_MAX = 20;

        // Jogo
        public static final int JOGO_NOME_MIN = 3;
        public static final int JOGO_NOME_MAX = 200;
        public static final int JOGO_DESCRICAO_MAX = 5000;
        public static final int JOGO_IMAGEM_URL_MAX = 2000;

        // Mural do grupo
        public static final int AVISO_TITULO_MAX = 200;
        public static final int AVISO_CONTEUDO_MAX = 20_000;

        // Classe Personagem
        public static final int CLASSE_NOME_MIN = 2;
        public static final int CLASSE_NOME_MAX = 100;
        public static final int CLASSE_DESCRICAO_MAX = 2000;

        // Raça
        public static final int RACA_NOME_MIN = 2;
        public static final int RACA_NOME_MAX = 100;
        public static final int RACA_DESCRICAO_MAX = 2000;

        // Habilidade
        public static final int CUSTO_ESSENCIA_MAX = 999;

        private Limites() {}
    }

    public static final class Condicao {
        public static final String NOME_OBRIGATORIO = "Dê um nome à condição";
        public static final String NOME_TAMANHO = "O nome tem no máximo 50 caracteres";
        public static final String NOME_INVALIDO = "O nome da condição tem de 1 a 50 caracteres.";
        public static final String DESCRICAO_TAMANHO = "A descrição tem no máximo 500 caracteres";
        public static final String COR_OBRIGATORIA = "Informe a cor";
        public static final String COR_FORMATO = "A cor deve estar no formato #RRGGBB";
        public static final String DURACAO_OBRIGATORIA = "Informe quanto a condição dura";
        public static final String RODADAS_FAIXA = "As rodadas vão de 1 a 99";
        public static final String RODADAS_OBRIGATORIAS = "Informe por quantas rodadas (1 a 99).";
        public static final String DANO_FAIXA = "O dano por rodada vai de 0 a 999";
        public static final String JOGO_OBRIGATORIO = "Informe o jogo";
        public static final String EFEITO_SEM_ALVO = "Há um efeito sem alvo.";
        public static final String EFEITO_ALVO_OBRIGATORIO = "Escolha o que o efeito muda";
        public static final String EFEITO_VALOR_OBRIGATORIO = "Informe o valor do efeito";
        public static final String EFEITO_VALOR_FAIXA = "O valor vai de -999 a 999";
        public static final String EFEITO_VALOR_ZERO = "O valor deve ser diferente de zero, entre -999 e 999.";
        public static final String EFEITO_ALVO_INEXISTENTE = "Escolha um alvo que exista neste jogo.";
        public static final String EFEITO_ALVO_REPETIDO = "O mesmo alvo aparece duas vezes na condição.";
        public static final String EFEITOS_DEMAIS = "Uma condição tem no máximo 30 efeitos.";
        public static final String ARQUIVO_EFEITO_SEM_ALVO = "Há um efeito de condição sem alvo no arquivo.";
        public static final String OBRIGATORIA = "Escolha a condição";
        public static final String PERSONAGENS_OBRIGATORIOS = "Escolha ao menos um personagem";
        public static final String LOTE_MAXIMO = "No máximo 50 personagens por vez";
        public static final String RODADA_MAXIMO = "No máximo 100 personagens por vez";
        public static final String ACAO_OBRIGATORIA = "Informe o identificador da ação";
        public static final String ACAO_INVALIDA = "Identificador de ação inválido";
        public static final String SO_EM_JOGO = "Só dá para aplicar condição em personagem em jogo.";
        public static final String SO_MESTRE_APLICA = "Só o Mestre aplica esta condição.";
        public static final String SO_MESTRE_RETIRA = "Só o Mestre retira esta condição.";
        public static final String FICHA_DE_OUTRO_JOGO = "Personagem não encontrado neste jogo.";
    }

    // ===== HABILIDADE =====
    public static final class Habilidade {
        public static final String CUSTO_ESSENCIA_FAIXA = "O custo de essência vai de 0 a 999";
        public static final String ESCOLHA_OU_NOMEIE = "Escolha uma da lista ou dê um nome à sua.";
        public static final String DE_OUTRO_JOGO = "Essa habilidade não é deste jogo.";
        public static final String REPETIDA = "Essa habilidade já está na ficha.";
        public static final String DA_LISTA_NAO_SE_EDITA = "Habilidade da lista se edita no cadastro do jogo.";
        public static final String LIMITE_DA_FICHA = "A ficha já tem 50 habilidades.";
        public static final String EM_USO_SEM_NOMES =
                "Não é possível excluir: esta habilidade está em uso em fichas do jogo. Peça ao Mestre.";
        public static final String SO_O_MESTRE_DEFINE = "Só o Mestre define classe, nível e evolução.";
        public static final String JA_TEM_POSTERIOR = "A ficha já tem %s, que vem depois desta.";
        public static final String DE_OUTRA_CLASSE = "Essa habilidade é de outra classe.";
        public static final String CHEGA_NO_NIVEL = "Essa habilidade chega no nível %d.";
        public static final String SO_O_MESTRE_ENTREGA = "Neste jogo, quem entrega as habilidades é o Mestre.";
        public static final String EVOLUCAO_EM_CIRCULO = "Esta evolução dá a volta e chega nela mesma.";

        private Habilidade() {}
    }
}
