package br.senac.sertaocarioca;

import br.senac.sertaocarioca.config.ConfigBanco;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;

/**
 * Sertão Carioca: API em Spring Boot + telas em React + banco MySQL (porta 3306).
 * Para rodar: execute este main (IntelliJ/VS Code) ou "mvn spring-boot:run" dentro da pasta backend.
 */
@SpringBootApplication
public class SertaoCariocaApplication {

    public static void main(String[] args) {
        ConfigBanco cfg = ConfigBanco.carregar();
        System.out.println("\n  Conectando ao banco de dados: " + cfg.destino() + " ...");
        try {
            String versao = cfg.testarConexao();
            System.out.println("  ✔ Conectado ao MySQL " + versao);
        } catch (ConfigBanco.ErroInicio e) {
            System.err.println("\n  ✖ Não foi possível iniciar o sistema.\n");
            System.err.println("  " + e.getMessage().replace("\n", "\n  "));
            if (e.getCause() != null) System.err.println("\n  (detalhe técnico: " + e.getCause().getMessage() + ")");
            System.err.println();
            System.exit(1);
            return;
        }
        SpringApplication app = new SpringApplication(SertaoCariocaApplication.class);
        app.setDefaultProperties(cfg.propriedadesSpring());
        app.run(args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void noAr(ApplicationReadyEvent ev) {
        Environment env = ev.getApplicationContext().getEnvironment();
        String porta = env.getProperty("local.server.port", env.getProperty("server.port", "8080"));
        ConfigBanco cfg = ConfigBanco.atual();
        System.out.println("\n  Sertão Carioca no ar!");
        System.out.println("  Sistema:        http://localhost:" + porta);
        System.out.println("  Painel equipe:  http://localhost:" + porta + "/#/equipe   (usuário: admin)");
        System.out.println("  Banco de dados: " + cfg.banco + " em " + cfg.servidor() + "\n");
    }
}
