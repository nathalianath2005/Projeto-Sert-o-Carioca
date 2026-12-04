package br.senac.sertaocarioca.seguranca;

import br.senac.sertaocarioca.erro.ErroHttp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Exige login nas rotas /api/admin/** e /api/logout. A sessão fica no atributo "sessao" da requisição. */
@Component
public class FiltroEquipe implements HandlerInterceptor {

    public static final String ATRIBUTO = "sessao";
    private final Sessoes sessoes;

    public FiltroEquipe(Sessoes sessoes) { this.sessoes = sessoes; }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if ("OPTIONS".equals(req.getMethod())) return true;
        Sessoes.Sessao s = sessoes.obter(req.getHeader("Authorization"));
        if (s == null) throw new ErroHttp(401, "Faça login para continuar.");
        req.setAttribute(ATRIBUTO, s);
        return true;
    }
}
