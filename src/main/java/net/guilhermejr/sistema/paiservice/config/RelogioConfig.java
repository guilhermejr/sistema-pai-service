package net.guilhermejr.sistema.paiservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class RelogioConfig {

    /** Datas de estoque, compras e receitas são as da Bahia, mesmo rodando fora do container (local, sem TZ). */
    @Bean
    Clock relogio() {
        return Clock.system(ZoneId.of("America/Bahia"));
    }

}
