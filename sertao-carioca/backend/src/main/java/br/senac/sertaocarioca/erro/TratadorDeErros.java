package br.senac.sertaocarioca.erro;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

/** Transforma qualquer erro em resposta {"erro": "mensagem"}, como o front espera. */
@RestControllerAdvice
public class TratadorDeErros {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);

    private static ResponseEntity<Object> json(int status, String msg) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(Map.of("erro", msg));
    }

    @ExceptionHandler(ErroHttp.class)
    public ResponseEntity<Object> erroHttp(ErroHttp e) {
        return json(e.getStatus(), e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Object> jsonInvalido() {
        return json(400, "JSON inválido.");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Object> naoEncontrado(HttpServletRequest req) {
        if (req.getRequestURI().startsWith("/api/")) return json(404, "Rota não encontrada.");
        return ResponseEntity.status(HttpStatus.NOT_FOUND).contentType(MediaType.TEXT_PLAIN).body("Página não encontrada.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Object> metodo() {
        return json(405, "Método não permitido.");
    }

    @ExceptionHandler({ CannotGetJdbcConnectionException.class, DataAccessResourceFailureException.class })
    public ResponseEntity<Object> semBanco(Exception e) {
        LOG.error("Falha de conexão com o banco", e);
        return json(503, "Não foi possível falar com o banco de dados agora. Tente novamente em instantes.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> outro(Exception e) {
        LOG.error("Erro interno", e);
        return json(500, "Erro interno do servidor.");
    }
}
