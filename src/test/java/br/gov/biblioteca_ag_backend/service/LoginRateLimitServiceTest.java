package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.exceptions.RateLimitExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class LoginRateLimitServiceTest {

    private static final String IP = "192.0.2.1";
    private static final String EMAIL = "leitor@example.test";
    private final AtomicLong relogio = new AtomicLong();
    private LoginRateLimitService service;

    @BeforeEach
    void preparar() {
        service = new LoginRateLimitService(20, 5, 120, 1000, relogio::get);
    }

    private void avancar(Duration duracao) {
        relogio.addAndGet(duracao.toNanos());
    }

    @Test
    void permiteCincoTentativasEBloqueiaASextaPorEmail() {
        for (int i = 0; i < 5; i++) {
            service.registrarTentativa(IP, EMAIL);
        }
        var ex = assertThrows(RateLimitExceededException.class,
                () -> service.registrarTentativa(IP, EMAIL));
        assertEquals(120, ex.getSegundosRestantes());
    }

    @Test
    void limitaMesmoEmailEmIpsDiferentesENormalizaMaiusculas() {
        for (int i = 0; i < 5; i++) {
            service.registrarTentativa("192.0.2." + (i + 1), "LEITOR@example.test");
        }
        assertThrows(RateLimitExceededException.class,
                () -> service.registrarTentativa("192.0.2.99", EMAIL));
    }

    @Test
    void permiteVinteTentativasEBloqueiaAVigesimaPrimeiraPorIp() {
        for (int i = 0; i < 20; i++) {
            service.registrarTentativa(IP, "email" + i + "@example.test");
        }
        assertThrows(RateLimitExceededException.class,
                () -> service.registrarTentativa(IP, "outro@example.test"));
        assertDoesNotThrow(() -> service.registrarTentativa("192.0.2.2", "outro@example.test"));
    }

    @Test
    void tentativaComEmailBloqueadoTambemConsomeCotaDoIp() {
        for (int i = 0; i < 5; i++) {
            service.registrarTentativa(IP, EMAIL);
        }
        for (int i = 0; i < 15; i++) {
            assertThrows(RateLimitExceededException.class,
                    () -> service.registrarTentativa(IP, EMAIL));
        }
        assertThrows(RateLimitExceededException.class,
                () -> service.registrarTentativa(IP, "outro@example.test"));
    }

    @Test
    void bloqueioNaoProlongaJanelaEEsperaArredondaParaCima() {
        for (int i = 0; i < 5; i++) {
            service.registrarTentativa(IP, EMAIL);
        }
        avancar(Duration.ofMillis(34_100));
        var ex = assertThrows(RateLimitExceededException.class,
                () -> service.registrarTentativa(IP, EMAIL));
        assertEquals(86, ex.getSegundosRestantes());
        avancar(Duration.ofMillis(85_899));
        assertEquals(1, assertThrows(RateLimitExceededException.class,
                () -> service.registrarTentativa(IP, EMAIL)).getSegundosRestantes());
        avancar(Duration.ofMillis(1));
        assertDoesNotThrow(() -> service.registrarTentativa(IP, EMAIL));
    }

    @Test
    void sucessoLimpaEmailMasNaoIp() {
        for (int i = 0; i < 4; i++) {
            service.registrarTentativa(IP, EMAIL);
        }
        service.registrarSucesso(service.registrarTentativa(IP, EMAIL));
        for (int i = 0; i < 5; i++) {
            service.registrarTentativa(IP, EMAIL);
        }
        for (int i = 0; i < 10; i++) {
            service.registrarTentativa(IP, "outro" + i + "@example.test");
        }
        assertThrows(RateLimitExceededException.class,
                () -> service.registrarTentativa(IP, "novo@example.test"));
    }

    @Test
    void sucessoAntigoNaoApagaTentativasMaisRecentes() {
        var antiga = service.registrarTentativa(IP, EMAIL);
        for (int i = 0; i < 4; i++) {
            service.registrarTentativa(IP, EMAIL);
        }
        service.registrarSucesso(antiga);
        assertThrows(RateLimitExceededException.class,
                () -> service.registrarTentativa(IP, EMAIL));
    }

    @Test
    void sucessoDeJanelaExpiradaNaoApagaJanelaNova() {
        var antiga = service.registrarTentativa(IP, EMAIL);
        avancar(Duration.ofSeconds(120));
        for (int i = 0; i < 5; i++) {
            service.registrarTentativa(IP, EMAIL);
        }
        service.registrarSucesso(antiga);
        assertThrows(RateLimitExceededException.class,
                () -> service.registrarTentativa(IP, EMAIL));
    }

    @Test
    void cacheSaturadoNaoDescartaContadoresAtivosParaAdmitirNovasChaves() {
        var limitado = new LoginRateLimitService(20, 2, 120, 1, relogio::get);
        limitado.registrarTentativa(IP, EMAIL);
        limitado.registrarTentativa(IP, EMAIL);
        assertThrows(RateLimitExceededException.class,
                () -> limitado.registrarTentativa(IP, "outro@example.test"));
        assertThrows(RateLimitExceededException.class,
                () -> limitado.registrarTentativa(IP, EMAIL));
        avancar(Duration.ofSeconds(120));
        assertDoesNotThrow(() -> limitado.registrarTentativa(IP, "outro@example.test"));
    }

    @Test
    void concorrenciaPorEmailNaoUltrapassaLimite() throws Exception {
        verificarConcorrencia(true, 5);
    }

    @Test
    void concorrenciaPorIpNaoUltrapassaLimite() throws Exception {
        verificarConcorrencia(false, 20);
    }

    private void verificarConcorrencia(boolean porEmail, long esperadas) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(16);
        CountDownLatch inicio = new CountDownLatch(1);
        try {
            List<Future<Boolean>> tarefas = new ArrayList<>();
            for (int i = 0; i < 50; i++) {
                int indice = i;
                tarefas.add(executor.submit(() -> {
                    inicio.await();
                    try {
                        service.registrarTentativa(
                                porEmail ? "192.0.2." + (indice + 1) : IP,
                                porEmail ? EMAIL : "leitor" + indice + "@example.test");
                        return true;
                    } catch (RateLimitExceededException ex) {
                        return false;
                    }
                }));
            }
            inicio.countDown();
            long admitidas = 0;
            for (Future<Boolean> tarefa : tarefas) {
                if (tarefa.get(5, TimeUnit.SECONDS)) {
                    admitidas++;
                }
            }
            assertEquals(esperadas, admitidas);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void rejeitaConfiguracaoInvalida() {
        assertThrows(IllegalArgumentException.class,
                () -> new LoginRateLimitService(0, 5, 120, 1000));
        assertThrows(IllegalArgumentException.class,
                () -> new LoginRateLimitService(20, 0, 120, 1000));
        assertThrows(IllegalArgumentException.class,
                () -> new LoginRateLimitService(20, 5, 0, 1000));
        assertThrows(IllegalArgumentException.class,
                () -> new LoginRateLimitService(20, 5, 120, 0));
    }
}
