package br.com.hydroom.rpg.fichacontrolador.exception;

import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.connector.ClientAbortException;
import org.apache.coyote.BadRequestException;
import org.apache.tomcat.util.http.fileupload.FileUploadException;
import org.apache.tomcat.util.http.fileupload.MultipartStream;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.io.EOFException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.SocketTimeoutException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Global exception handler para tratamento centralizado de exceções.
 * Implementa OWASP Security - não expõe detalhes internos do sistema.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /** Código SQL padrão, igual no PostgreSQL e no H2. */
    private static final String TEXTO_LONGO_DEMAIS = "22001";

    /**
     * Trata erros de validação de campos (Bean Validation).
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = error instanceof FieldError campo ? campo.getField() : error.getObjectName();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        log.warn("Erro de validação na requisição {} - Campos inválidos: {}",
                request.getRequestURI(), errors.keySet());

        ValidationErrorResponse response = new ValidationErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                ValidationMessages.Erro.DADOS_INVALIDOS,
                request.getRequestURI(),
                errors
        );

        return ResponseEntity.badRequest().body(response);
    }

    /**
     * Mesma validação quando o corpo é uma lista: o Spring lança outra exceção.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ValidationErrorResponse> handleMethodValidationException(
            HandlerMethodValidationException ex,
            HttpServletRequest request) {

        Map<String, String> errors = new HashMap<>();
        ex.getAllErrors().forEach(error -> errors.put(
                error instanceof FieldError campo ? campo.getField() : "requisicao",
                error.getDefaultMessage()));

        log.warn("Erro de validação na requisição {} - Campos inválidos: {}",
                request.getRequestURI(), errors.keySet());

        return ResponseEntity.badRequest().body(new ValidationErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                ValidationMessages.Erro.DADOS_INVALIDOS,
                request.getRequestURI(),
                errors));
    }

    /**
     * Trata erros de acesso negado (403 Forbidden).
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(
            AccessDeniedException ex,
            HttpServletRequest request) {

        log.warn("Tentativa de acesso negado ao recurso: {} - IP: {}",
                request.getRequestURI(),
                request.getRemoteAddr());

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.FORBIDDEN.value(),
                ValidationMessages.Seguranca.ACESSO_NEGADO,
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    /**
     * Trata erros de autenticação (401 Unauthorized).
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationException(
            AuthenticationException ex,
            HttpServletRequest request) {

        log.warn("Falha de autenticação ao acessar: {} - IP: {}",
                request.getRequestURI(),
                request.getRemoteAddr());

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.UNAUTHORIZED.value(),
                ValidationMessages.Seguranca.NAO_AUTENTICADO,
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    /**
     * Trata recurso não encontrado (404 Not Found).
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFoundException(
            ResourceNotFoundException ex,
            HttpServletRequest request) {

        log.warn("Recurso não encontrado: {} - {}", request.getRequestURI(), ex.getMessage());

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                ex.getMessage() != null ? ex.getMessage() : ValidationMessages.Erro.NAO_ENCONTRADO,
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    /**
     * Trata violações de regras de negócio.
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(
            BusinessException ex,
            HttpServletRequest request) {

        log.warn("Erro de negócio: {} - {}", request.getRequestURI(), ex.getMessage());

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                ex.getMessage() != null ? ex.getMessage() : ValidationMessages.Erro.OPERACAO_INVALIDA,
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
    }

    /**
     * Trata conflitos (409 Conflict) - recursos duplicados, etc.
     */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflictException(
            ConflictException ex,
            HttpServletRequest request) {

        log.warn("Conflito detectado: {} - {}", request.getRequestURI(), ex.getMessage());

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                ex.getMessage() != null ? ex.getMessage() : ValidationMessages.Erro.JA_EXISTE,
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    /**
     * Trata erros de validação customizados.
     */
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ValidationErrorResponse> handleCustomValidationException(
            ValidationException ex,
            HttpServletRequest request) {

        log.warn("Erro de validação customizada: {} - {}", request.getRequestURI(), ex.getMessage());

        ValidationErrorResponse response = new ValidationErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage() != null ? ex.getMessage() : ValidationMessages.Erro.DADOS_INVALIDOS,
                request.getRequestURI(),
                ex.getErrors()
        );

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(CampoForaDaRegraException.class)
    public ResponseEntity<ValidationErrorResponse> handleCampoForaDaRegra(
            CampoForaDaRegraException ex,
            HttpServletRequest request) {

        log.warn("Valor fora da regra: {} - {}", request.getRequestURI(), ex.getErrors().keySet());

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(new ValidationErrorResponse(
                LocalDateTime.now(),
                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                ex.getMessage(),
                request.getRequestURI(),
                ex.getErrors()));
    }

    @ExceptionHandler(ExcessoDePreviasException.class)
    public ResponseEntity<ErrorResponse> handleExcessoDePrevias(
            ExcessoDePreviasException ex, HttpServletRequest request) {
        return erroCliente(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage(), ex, request);
    }

    /**
     * Trata violações de integridade do banco de dados (constraints, unique, etc).
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolationException(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        if (ex.getMostSpecificCause() instanceof SQLException sql && TEXTO_LONGO_DEMAIS.equals(sql.getSQLState())) {
            return erroCliente(HttpStatus.BAD_REQUEST, ValidationMessages.Erro.DADOS_INVALIDOS, ex, request);
        }

        log.warn("Violação de integridade de dados: {} - {}",
                request.getRequestURI(),
                ex.getMostSpecificCause().getMessage());

        String message = ValidationMessages.Erro.INTEGRIDADE_DADOS;

        // Detecta tipo de violação para mensagem mais específica
        String errorMsg = ex.getMostSpecificCause().getMessage().toLowerCase();
        if (errorMsg.contains("unique") || errorMsg.contains("duplicate")) {
            message = ValidationMessages.Erro.JA_EXISTE;
        } else if (errorMsg.contains("foreign key") || errorMsg.contains("fk_")) {
            message = "Operação inválida: registro está sendo referenciado por outros dados";
        }

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                message,
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    /**
     * Impasse ou trava esgotada no banco: ele desfez este pedido inteiro, que pode ser repetido.
     */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleChoqueDeMudancas(
            PessimisticLockingFailureException ex, HttpServletRequest request) {
        log.warn("Choque de travas no banco: {} - {}",
                request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(LocalDateTime.now(),
                HttpStatus.CONFLICT.value(), ValidationMessages.Erro.CHOQUE_DE_MUDANCAS, request.getRequestURI()));
    }

    /**
     * Requisição mal formada: JSON inválido, parâmetro ausente ou de tipo errado.
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class, MissingServletRequestPartException.class})
    public ResponseEntity<ErrorResponse> handleRequisicaoInvalida(Exception ex, HttpServletRequest request) {
        return erroCliente(HttpStatus.BAD_REQUEST, ValidationMessages.Erro.DADOS_INVALIDOS, ex, request);
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ErrorResponse> handleEnvioDeArquivo(MultipartException ex, HttpServletRequest request) {
        return falhaDoServidor(ex) ? falhaNossa(ex, request) : handleRequisicaoInvalida(ex, request);
    }

    @ExceptionHandler(UncheckedIOException.class)
    public ResponseEntity<ErrorResponse> handleLeituraOuEscrita(UncheckedIOException ex, HttpServletRequest request) {
        return falhaNossa(ex, request);
    }

    /**
     * O envio falha pelo mesmo tipo de exceção nos dois casos: só a causa do fundo diz se foi o
     * disco ou a pasta temporária (nosso) ou o que chegou (arquivo cortado, conexão, formato).
     */
    private static boolean falhaDoServidor(Throwable erro) {
        return NestedExceptionUtils.getMostSpecificCause(erro) instanceof IOException causa
                && !(causa instanceof FileUploadException || causa instanceof MultipartStream.MalformedStreamException
                        || causa instanceof EOFException || causa instanceof SocketTimeoutException
                        || causa instanceof ClientAbortException || causa instanceof BadRequestException);
    }

    private ResponseEntity<ErrorResponse> falhaNossa(Exception ex, HttpServletRequest request) {
        String codigo = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        log.error("Erro [{}] em {}", codigo, request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ErrorResponse(LocalDateTime.now(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                ValidationMessages.Erro.INTERNO + " (código " + codigo + ")", request.getRequestURI()));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleTipoDeConteudo(
            HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return erroCliente(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ValidationMessages.Erro.DADOS_INVALIDOS, ex, request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleRotaInexistente(NoResourceFoundException ex, HttpServletRequest request) {
        return erroCliente(HttpStatus.NOT_FOUND, ValidationMessages.Erro.NAO_ENCONTRADO, ex, request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleVerboErrado(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return erroCliente(HttpStatus.METHOD_NOT_ALLOWED, ValidationMessages.Erro.OPERACAO_INVALIDA, ex, request);
    }

    private ResponseEntity<ErrorResponse> erroCliente(
            HttpStatus status, String mensagem, Exception ex, HttpServletRequest request) {
        log.warn("Requisição inválida: {} - {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(status).body(
                new ErrorResponse(LocalDateTime.now(), status.value(), mensagem, request.getRequestURI()));
    }

    /**
     * Trata exceções genéricas não previstas.
     * IMPORTANTE: Não expõe detalhes da exceção ao cliente (OWASP Security).
     */
    /** O navegador fechou o canal ou a conexão: não há a quem responder nem o que registrar. */
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void conexaoFechada() {
        // de propósito vazio
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {

        // Log completo apenas no servidor
        log.error("Erro não tratado ao processar requisição: {} - Erro: {}",
                request.getRequestURI(),
                ex.getMessage(),
                ex);

        // Resposta genérica ao cliente (sem detalhes internos)
        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                ValidationMessages.Erro.INTERNO,
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    /** Entrada recusada por nós: a mensagem é nossa e aparece. */
    @ExceptionHandler(DadosInvalidosException.class)
    public ResponseEntity<ErrorResponse> handleDadosInvalidos(DadosInvalidosException ex, HttpServletRequest request) {
        return erroCliente(HttpStatus.BAD_REQUEST, ex.getMessage(), ex, request);
    }

    /** A mensagem pode ser de biblioteca: vai só para o log. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
            IllegalArgumentException ex,
            HttpServletRequest request) {
        return erroCliente(HttpStatus.BAD_REQUEST, ValidationMessages.Erro.DADOS_INVALIDOS, ex, request);
    }

    /** Validação da entidade ao gravar: o pedido passou pelo DTO, mas o valor não serve. */
    @ExceptionHandler({ConstraintViolationException.class, TransactionSystemException.class})
    public ResponseEntity<?> handleEntidadeInvalida(RuntimeException ex, HttpServletRequest request) {
        if (NestedExceptionUtils.getMostSpecificCause(ex) instanceof ConstraintViolationException violacao) {
            // O pedido passou pela validação de entrada: quem montou o valor recusado fomos nós
            log.error("Valor recusado ao gravar: {} - {}", request.getRequestURI(), violacao.getConstraintViolations()
                    .stream().map(v -> v.getRootBeanClass().getSimpleName() + "." + v.getPropertyPath()).toList(), ex);
            Map<String, String> erros = new HashMap<>();
            violacao.getConstraintViolations().forEach(v -> erros.put(v.getPropertyPath().toString(), v.getMessage()));
            return ResponseEntity.badRequest().body(new ValidationErrorResponse(LocalDateTime.now(),
                    HttpStatus.BAD_REQUEST.value(), ValidationMessages.Erro.DADOS_INVALIDOS,
                    request.getRequestURI(), erros));
        }
        return handleGenericException(ex, request);
    }

    /**
     * Trata acesso proibido lançado programaticamente (403 Forbidden).
     * Diferente de {@link AccessDeniedException} do Spring Security,
     * este handler trata a exceção de domínio usada nos services.
     */
    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleForbiddenException(
            ForbiddenException ex,
            HttpServletRequest request) {

        log.warn("Acesso proibido: {} - {}", request.getRequestURI(), ex.getMessage());

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.FORBIDDEN.value(),
                ex.getMessage() != null ? ex.getMessage() : ValidationMessages.Seguranca.ACESSO_NEGADO,
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    /**
     * Trata falhas de comunicação com serviços externos (502 Bad Gateway).
     * Lançada pelo armazenamento de imagens quando o upload falha.
     */
    @ExceptionHandler(ExternalServiceException.class)
    public ResponseEntity<ErrorResponse> handleExternalServiceException(
            ExternalServiceException ex,
            HttpServletRequest request) {

        log.error("Falha de comunicação com serviço externo: {} - Erro: {}",
                request.getRequestURI(), ex.getMessage(), ex);

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_GATEWAY.value(),
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(response);
    }

    /**
     * Trata função não configurada no servidor (503 Service Unavailable).
     */
    @ExceptionHandler(ServicoNaoConfiguradoException.class)
    public ResponseEntity<ErrorResponse> handleServicoNaoConfiguradoException(
            ServicoNaoConfiguradoException ex,
            HttpServletRequest request) {

        log.warn("Função não configurada: {} - {}", request.getRequestURI(), ex.getMessage());

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }

    /**
     * Trata upload acima do limite configurado (413 Content Too Large).
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException ex,
            HttpServletRequest request) {

        log.warn("Upload acima do limite: {}", request.getRequestURI());

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONTENT_TOO_LARGE.value(),
                "A imagem é grande demais. O limite é 10 MB.",
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).body(response);
    }
}
