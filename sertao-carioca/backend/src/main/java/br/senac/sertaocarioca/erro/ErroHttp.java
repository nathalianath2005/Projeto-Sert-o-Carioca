package br.senac.sertaocarioca.erro;

/** Erro com código HTTP e mensagem em português, devolvido ao navegador como {"erro": "..."}. */
public class ErroHttp extends RuntimeException {
    private final int status;

    public ErroHttp(int status, String mensagem) {
        super(mensagem);
        this.status = status;
    }

    public int getStatus() { return status; }
}
