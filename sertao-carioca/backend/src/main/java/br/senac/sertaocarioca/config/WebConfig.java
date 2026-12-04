package br.senac.sertaocarioca.config;

import br.senac.sertaocarioca.seguranca.FiltroEquipe;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final FiltroEquipe filtroEquipe;

    public WebConfig(FiltroEquipe filtroEquipe) { this.filtroEquipe = filtroEquipe; }

    /** Pasta das fotos dos pratos: backend/uploads (no banco fica só o caminho /uploads/arquivo.jpg). */
    public static Path pastaUploads() {
        Path aqui = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        Path pasta = Files.isRegularFile(aqui.resolve("pom.xml")) ? aqui.resolve("uploads")
                : Files.isDirectory(aqui.resolve("backend")) ? aqui.resolve("backend").resolve("uploads")
                : aqui.resolve("uploads");
        try { Files.createDirectories(pasta); } catch (IOException e) { throw new UncheckedIOException(e); }
        return pasta;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(filtroEquipe).addPathPatterns("/api/admin/**", "/api/logout");
        // respostas da API nunca ficam em cache no navegador
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object h) {
                res.setHeader("Cache-Control", "no-store");
                return true;
            }
        }).addPathPatterns("/api/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String local = pastaUploads().toUri().toString();
        if (!local.endsWith("/")) local += "/";
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(local)
                .setCacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES));
        // arquivos do React com "hash" no nome podem ficar em cache por muito tempo
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable());
    }

    /** Datas no JSON como "2026-12-03 14:05:00" (igual ao HeidiSQL e à versão anterior). */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer formatoDatas() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return b -> b.serializerByType(LocalDateTime.class, new LocalDateTimeSerializer(f))
                .serializerByType(Timestamp.class, new JsonSerializer<Timestamp>() {
                    @Override
                    public void serialize(Timestamp v, JsonGenerator g, SerializerProvider p) throws IOException {
                        g.writeString(v.toLocalDateTime().format(f));
                    }
                });
    }
}
