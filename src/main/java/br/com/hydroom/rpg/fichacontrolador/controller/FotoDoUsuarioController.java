package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.service.FotoDoUsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/usuarios")
@PreAuthorize("isAuthenticated()")
@Tag(name = "Usuários - Foto", description = "Foto da pessoa no lugar da do Google")
public class FotoDoUsuarioController {

    private final FotoDoUsuarioService service;

    @PostMapping("/me/foto")
    @Operation(summary = "Enviar a própria foto",
               description = "multipart: arquivo e miniatura (opcional). JPEG, PNG, WebP ou GIF, até 10 MB.")
    public ResponseEntity<ImagemCadastroResponse> por(
            // Opcional aqui: a falta do arquivo dá 400 no service
            @RequestParam(value = "arquivo", required = false) MultipartFile arquivo,
            @RequestParam(value = "miniatura", required = false) MultipartFile miniatura) {
        Usuario usuario = service.por(arquivo, miniatura);
        String url = usuario.urlDaFoto();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ImagemCadastroResponse(url, url + "&tamanho=miniatura"));
    }

    @DeleteMapping("/me/foto")
    @Operation(summary = "Voltar à foto do Google")
    public ResponseEntity<Void> tirar() {
        service.tirar();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/foto/arquivo")
    @Operation(summary = "Arquivo da foto enviada: a própria pessoa, quem tem jogo em comum e o ADMIN")
    public ResponseEntity<InputStreamResource> arquivo(
            @PathVariable Long id,
            @RequestParam(value = "tamanho", required = false) String tamanho) {
        // Duas chamadas de propósito: a conexão do banco é solta antes de falar com o R2
        String chave = service.localizarArquivo(id, "miniatura".equals(tamanho));
        var arquivo = service.abrirArquivo(chave, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.tipo()))
                .contentLength(arquivo.tamanho())
                // O endereço muda a cada troca: o aparelho pode guardar por muito tempo
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .body(new InputStreamResource(arquivo.fluxo()));
    }
}
