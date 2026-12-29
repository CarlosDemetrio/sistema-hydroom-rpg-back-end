package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.VisibilidadeDeItens;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import br.com.hydroom.rpg.fichacontrolador.model.BaseEntity;
import br.com.hydroom.rpg.fichacontrolador.model.ComImagem;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.controller.Copias;
import br.com.hydroom.rpg.fichacontrolador.service.ImagemDeCadastroService;
import br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;

/** Imagem opcional de raças e itens. */
@RestController
@RequiredArgsConstructor
@Tag(name = "Imagens dos cadastros", description = "Imagem opcional de raças e itens")
@RequestMapping("/api/v1/configuracoes")
public class ImagemDeCadastroController {

    private final ImagemDeCadastroService service;
    private final VisibilidadeDeItens visibilidadeDeItens;

    @Value("${app.cache.cloudflare:true}")
    private boolean cloudflare;

    @PostMapping("/racas/{id}/imagem")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Pôr ou trocar a imagem da raça",
               description = "multipart: arquivo e miniatura (opcional). JPEG, PNG, WebP ou GIF, até 10 MB.")
    public ResponseEntity<ImagemCadastroResponse> porDaRaca(
            @PathVariable Long id,
            // Opcionais aqui para a permissão ser conferida antes; a falta do arquivo dá 400 no service
            @RequestParam(value = "arquivo", required = false) MultipartFile arquivo,
            @RequestParam(value = "miniatura", required = false) MultipartFile miniatura) {
        var imagem = service.por(Raca.class, id, arquivo, miniatura);
        return ResponseEntity.status(HttpStatus.CREATED).body(ImagemCadastroResponse.de("racas", id, imagem));
    }

    @DeleteMapping("/racas/{id}/imagem")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Tirar a imagem da raça")
    public ResponseEntity<Void> tirarDaRaca(@PathVariable Long id) {
        service.tirar(Raca.class, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/racas/{id}/imagem/arquivo")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('RACA', #id)")
    @Operation(summary = "Arquivo da imagem da raça", description = "tamanho=miniatura devolve a versão pequena.")
    public ResponseEntity<InputStreamResource> arquivoDaRaca(
            @PathVariable Long id,
            @RequestParam(value = "tamanho", required = false) String tamanho,
            @RequestHeader(value = "X-Copias", required = false) String copias) {
        return arquivo(Raca.class, id, tamanho, copias);
    }

    @PostMapping("/itens/{id}/imagem")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('ITEM', #id)")
    @Operation(summary = "Pôr ou trocar a imagem do item",
               description = "multipart: arquivo e miniatura (opcional). JPEG, PNG, WebP ou GIF, até 10 MB.")
    public ResponseEntity<ImagemCadastroResponse> porDoItem(
            @PathVariable Long id,
            // Opcionais aqui para a permissão ser conferida antes; a falta do arquivo dá 400 no service
            @RequestParam(value = "arquivo", required = false) MultipartFile arquivo,
            @RequestParam(value = "miniatura", required = false) MultipartFile miniatura) {
        var imagem = service.por(ItemConfig.class, id, arquivo, miniatura);
        return ResponseEntity.status(HttpStatus.CREATED).body(ImagemCadastroResponse.de("itens", id, imagem));
    }

    @DeleteMapping("/itens/{id}/imagem")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('ITEM', #id)")
    @Operation(summary = "Tirar a imagem do item")
    public ResponseEntity<Void> tirarDoItem(@PathVariable Long id) {
        service.tirar(ItemConfig.class, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/itens/{id}/imagem/arquivo")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('ITEM', #id)")
    @Operation(summary = "Arquivo da imagem do item", description = "tamanho=miniatura devolve a versão pequena.")
    public ResponseEntity<InputStreamResource> arquivoDoItem(
            @PathVariable Long id,
            @RequestParam(value = "tamanho", required = false) String tamanho,
            @RequestHeader(value = "X-Copias", required = false) String copias) {
        visibilidadeDeItens.exigirVisivel(id);
        return arquivo(ItemConfig.class, id, tamanho, copias);
    }

    private <T extends BaseEntity & ComImagem> ResponseEntity<InputStreamResource> arquivo(Class<T> tipo, Long id,
                                                                                         String tamanho,
                                                                                         String copias) {
        // Duas chamadas de propósito: a conexão do banco é solta antes de falar com o R2
        String chave = service.localizarArquivo(tipo, id, "miniatura".equals(tamanho));
        // O selo não mostra a chave do arquivo
        String selo = PacotesProntos.resumo(chave);
        // O endereço muda a cada troca: o aparelho pode guardar por muito tempo
        CacheControl guardar = CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable();
        if (cloudflare && Copias.tem(copias, selo)) {
            // A borda já tem o arquivo: nem abre o armazenamento
            return ResponseEntity.noContent().cacheControl(guardar)
                    .header("X-Selo", selo).header("X-Copia", "usar").build();
        }
        var arquivo = service.abrirArquivo(chave, id);
        var resposta = ResponseEntity.ok().header("X-Selo", selo);
        if (cloudflare) {
            resposta.header("X-Copia", "guardar");
        }
        return resposta
                .contentType(MediaType.parseMediaType(arquivo.tipo()))
                .contentLength(arquivo.tamanho())
                .cacheControl(guardar)
                .body(new InputStreamResource(arquivo.fluxo()));
    }
}
