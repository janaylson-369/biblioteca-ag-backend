package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.exceptions.RateLimitExceededException;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Service
public class LoginRateLimitService {

    private final Cache<String, Janela> ips;
    private final Cache<String, Janela> emails;
    private final int limiteIp;
    private final int limiteEmail;
    private final long duracaoNanos;
    private final long capacidade;
    private final Ticker ticker;

    @Autowired
    public LoginRateLimitService(
            @Value("${app.security.login.rate-limit.ip:20}") int limiteIp,
            @Value("${app.security.login.rate-limit.email:5}") int limiteEmail,
            @Value("${app.security.login.rate-limit.window-seconds:120}") long segundos,
            @Value("${app.security.login.rate-limit.max-cache-size:100000}") long capacidade
    ) {
        this(limiteIp, limiteEmail, segundos, capacidade, Ticker.systemTicker());
    }

    // Relógio monotônico injetável para testar a expiração sem Thread.sleep.
    LoginRateLimitService(int limiteIp, int limiteEmail, long segundos,
                          long capacidade, Ticker ticker) {
        if (limiteIp <= 0 || limiteEmail <= 0 || segundos <= 0 || capacidade <= 0) {
            throw new IllegalArgumentException("Os limites de login devem ser positivos.");
        }
        this.limiteIp = limiteIp;
        this.limiteEmail = limiteEmail;
        this.duracaoNanos = Duration.ofSeconds(segundos).toNanos();
        this.capacidade = capacidade;
        this.ticker = Objects.requireNonNull(ticker);
        this.ips = criarCache(segundos);
        this.emails = criarCache(segundos);
    }

    private Cache<String, Janela> criarCache(long segundos) {
        return Caffeine.newBuilder()
                .ticker(ticker)
                .expireAfterWrite(Duration.ofSeconds(segundos))
                .maximumSize(capacidade)
                .build();
    }

    /**
     * Reserva uma tentativa antes da operação de autenticação.
     * O bloqueio curto protege a verificação e os dois contadores juntos;
     * BCrypt e consultas ao banco executam fora desse bloqueio.
     */
    public synchronized Tentativa registrarTentativa(String ip, String email) {
        String chaveIp = Objects.requireNonNull(ip).strip();
        String chaveEmail = Objects.requireNonNull(email).strip().toLowerCase(Locale.ROOT);
        long agora = ticker.read();

        Janela janelaIp = obterJanela(ips, chaveIp, agora);
        Janela janelaEmail = obterJanela(emails, chaveEmail, agora);

        if (janelaIp != null && janelaIp.tentativas >= limiteIp) {
            long espera = segundosRestantes(janelaIp, agora);
            if (janelaEmail != null && janelaEmail.tentativas >= limiteEmail) {
                espera = Math.max(espera, segundosRestantes(janelaEmail, agora));
            }
            throw new RateLimitExceededException(espera);
        }

        // Mesmo se o e-mail estiver bloqueado, a solicitação consome a cota do IP.
        if (janelaIp == null) {
            janelaIp = criarJanela(ips, chaveIp, agora);
        }
        janelaIp.tentativas++;

        if (janelaEmail != null && janelaEmail.tentativas >= limiteEmail) {
            throw new RateLimitExceededException(segundosRestantes(janelaEmail, agora));
        }
        if (janelaEmail == null) {
            janelaEmail = criarJanela(emails, chaveEmail, agora);
        }
        janelaEmail.tentativas++;
        return new Tentativa(chaveEmail, janelaEmail, janelaEmail.tentativas);
    }

    /**
     * Um sucesso limpa apenas a janela do e-mail, nunca a do IP.
     * Se uma tentativa mais recente já começou, não limpa seu contador.
     */
    public synchronized void registrarSucesso(Tentativa tentativa) {
        Objects.requireNonNull(tentativa);
        Janela atual = emails.getIfPresent(tentativa.email);
        if (atual == tentativa.janela && atual.tentativas == tentativa.numero) {
            emails.invalidate(tentativa.email);
        }
    }

    private Janela obterJanela(Cache<String, Janela> cache, String chave, long agora) {
        Janela janela = cache.getIfPresent(chave);
        if (janela != null && agora - janela.inicio >= duracaoNanos) {
            cache.invalidate(chave);
            return null;
        }
        return janela;
    }

    private Janela criarJanela(Cache<String, Janela> cache, String chave, long agora) {
        // Não expulsa contadores ativos para admitir chaves novas quando cheio.
        // Em saturação, falha de forma fechada até que entradas expirem.
        if (cache.estimatedSize() >= capacidade) {
            cache.cleanUp();
            if (cache.estimatedSize() >= capacidade) {
                throw new RateLimitExceededException(segundosDaJanela());
            }
        }
        Janela janela = new Janela(agora);
        cache.put(chave, janela);
        return janela;
    }

    private long segundosDaJanela() {
        return TimeUnit.NANOSECONDS.toSeconds(duracaoNanos);
    }

    private long segundosRestantes(Janela janela, long agora) {
        long restantes = duracaoNanos - (agora - janela.inicio);
        long segundo = TimeUnit.SECONDS.toNanos(1);
        return Math.max(1L, restantes / segundo + (restantes % segundo == 0 ? 0 : 1));
    }

    private static final class Janela {
        private final long inicio;
        private int tentativas;

        private Janela(long inicio) {
            this.inicio = inicio;
        }
    }

    public static final class Tentativa {
        private final String email;
        private final Janela janela;
        private final int numero;

        private Tentativa(String email, Janela janela, int numero) {
            this.email = email;
            this.janela = janela;
            this.numero = numero;
        }
    }
}
