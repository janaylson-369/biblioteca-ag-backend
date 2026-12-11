package br.gov.biblioteca_ag_backend.exceptions;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RequestValidationException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(RequestValidationException ex) {
        return criarResposta(HttpStatus.BAD_REQUEST, ex.getErrors());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex) {
        return criarResposta(HttpStatus.NOT_FOUND, ex.getCampo(), ex.getMessage());
    }

    @ExceptionHandler(EmptyRequestException.class)
    public ResponseEntity<Map<String, Object>> handleEmptyRequest(EmptyRequestException ex) {
        return criarResposta(HttpStatus.BAD_REQUEST, ex.getCampo(), ex.getMessage());
    }

    @ExceptionHandler(ResourceAlreadyExistsException.class)
    public ResponseEntity<Map<String, Object>> handleResourceAlreadyExists(ResourceAlreadyExistsException ex) {
        return criarResposta(HttpStatus.CONFLICT, ex.getCampo(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

        return criarResposta(HttpStatus.BAD_REQUEST, errors);
    }

    // ==================================================
    // AUTENTICAÇÃO E AUTORIZAÇÃO
    // ==================================================

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<Map<String, Object>> handleRateLimit(RateLimitExceededException ex) {

        Map<String, Object> resposta = new HashMap<>();
        resposta.put("errors", Map.of("autenticacao", ex.getMessage()));
        resposta.put("segundosRestantes", ex.getSegundosRestantes());

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, Long.toString(ex.getSegundosRestantes()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(resposta);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleBadCredentials(BadCredentialsException ex) {
        return criarResposta(HttpStatus.UNAUTHORIZED, "autenticacao", "E-mail ou senha inválidos.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        return criarResposta(HttpStatus.FORBIDDEN, "autorizacao", "Você não possui permissão para realizar esta operação.");
    }

    // ==================================================
    // REQUISIÇÕES E UPLOADS
    // ==================================================

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return criarResposta(HttpStatus.PAYLOAD_TOO_LARGE, "arquivo", "O arquivo ou a requisição ultrapassa o tamanho permitido.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleMessageNotReadable(HttpMessageNotReadableException ex) {
        return criarResposta(HttpStatus.BAD_REQUEST, "dados", "O corpo da requisição está ausente ou possui formato inválido.");
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Map<String, Object>> handleMissingRequestPart(MissingServletRequestPartException ex) {
        return criarResposta(HttpStatus.BAD_REQUEST, ex.getRequestPartName(), "O campo informado é obrigatório.");
    }

    // ==================================================
    // BANCO DE DADOS
    // ==================================================

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {

        log.warn("Violação de integridade no banco de dados.", ex);

        return criarResposta(HttpStatus.CONFLICT, "integridade", "A operação viola uma restrição de integridade dos dados.");
    }

    // ==================================================
    // ERROS HTTP
    // ==================================================

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatus(ResponseStatusException ex) {

        HttpStatusCode status = ex.getStatusCode();

        String mensagem;

        if (status.is5xxServerError()) {

            log.error("Erro interno durante o processamento.", ex);

            mensagem = "Ocorreu um erro interno ao processar a solicitação.";

        } else {

            mensagem = ex.getReason() != null ? ex.getReason() : "Não foi possível processar a solicitação.";
        }

        return criarResposta(status, "erro", mensagem);
    }

    // ==================================================
    // CONSTRUÇÃO DAS RESPOSTAS
    // ==================================================

    private ResponseEntity<Map<String, Object>> criarResposta(HttpStatusCode status, String campo, String mensagem) {

        Map<String, String> errors = new HashMap<>();

        errors.put(campo, mensagem);

        return criarResposta(status, errors);
    }

    private ResponseEntity<Map<String, Object>> criarResposta(HttpStatusCode status, Map<String, String> errors) {

        Map<String, Object> errorResponse = new HashMap<>();

        errorResponse.put("errors", errors);

        return ResponseEntity.status(status).body(errorResponse);
    }
}