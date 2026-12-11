package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;
import net.coobird.thumbnailator.Thumbnails;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.Normalizer;
import java.time.Duration;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class CapaStorageService {

    private static final Logger log = LoggerFactory.getLogger(CapaStorageService.class);
    private static final long LIMITE_ORIGINAL = 10L * 1024 * 1024;
    private static final long LIMITE_FINAL = 2L * 1024 * 1024;
    private static final int TAMANHO_ALVO = 40 * 1024;
    private static final int LIMITE_DIMENSAO = 8000;
    private static final int DIMENSAO_FINAL = 800;
    private static final double[] ESCALAS = {1.0, 0.85, 0.70, 0.55, 0.40, 0.25, 0.15};
    private static final double[] QUALIDADES = {0.85, 0.70, 0.55, 0.40, 0.30, 0.20};
    private static final Set<String> FORMATOS = Set.of("JPEG", "JPG", "PNG", "BMP", "WEBP");
    private static final Pattern CAMINHO_CAPA = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*-[1-9][0-9]*/capa\\.webp");
    private static final Pattern CAMINHO_LEGADO = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.webp");

    private final String supabaseUrl;
    private final String serviceKey;
    private final String bucket;
    private final HttpClient httpClient;

    public CapaStorageService(
            @Value("${supabase.url}") String supabaseUrl,
            @Value("${supabase.service-key}") String serviceKey,
            @Value("${supabase.bucket:capas}") String bucket
    ) {
        if (supabaseUrl == null || supabaseUrl.isBlank()
                || serviceKey == null || serviceKey.isBlank()
                || bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("Configurações do Supabase incompletas.");
        }
        this.supabaseUrl = supabaseUrl.strip().replaceAll("/+$", "");
        this.serviceKey = serviceKey.strip();
        this.bucket = bucket.strip();

        URI uri = URI.create(this.supabaseUrl);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || uri.getUserInfo() != null || uri.getQuery() != null
                || uri.getFragment() != null || !uri.getPath().isEmpty()) {
            throw new IllegalArgumentException("A URL do Supabase deve ser uma URL HTTPS válida.");
        }
        if (!this.bucket.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException("Nome do bucket inválido.");
        }
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    // ==================================================
    // OPERAÇÕES PÚBLICAS
    // ==================================================

    public String salvar(MultipartFile arquivo, String tituloLivro, Long idLivro) {
        return salvar(arquivo, tituloLivro, idLivro, false);
    }

    public String salvar(MultipartFile arquivo, String tituloLivro, Long idLivro, boolean sobrescrever) {
        validarArquivo(arquivo);
        String caminho = gerarCaminho(tituloLivro, idLivro);
        try {
            BufferedImage original = lerImagem(arquivo.getBytes());
            verificarEncoderWebp();
            byte[] imagemWebp = comprimir(redimensionar(original));
            return armazenar(caminho, imagemWebp, sobrescrever);
        } catch (IOException e) {
            log.error("Falha ao processar a capa.", e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Erro ao processar ou salvar a capa.", e);
        }
    }

    public String gerarUrlPublica(String tituloLivro, Long idLivro) {
        return prefixoPublico() + gerarCaminho(tituloLivro, idLivro);
    }

    public boolean mesmoObjeto(String primeira, String segunda) {
        if (primeira == null || primeira.isBlank() || segunda == null || segunda.isBlank()) {
            return false;
        }
        return extrairCaminho(primeira).equals(extrairCaminho(segunda));
    }

    public void excluir(String urlCapa) {
        if (urlCapa == null || urlCapa.isBlank()) {
            return;
        }
        String caminho = extrairCaminho(urlCapa);
        HttpRequest request = criarRequisicao(prefixoObjeto() + caminho)
                .DELETE()
                .build();
        int status = executarRequisicao(request);
        if (status == 404) {
            return;
        }
        validarResposta(status, "excluir", caminho);
    }

    // ==================================================
    // VALIDAÇÕES
    // ==================================================

    private void validarArquivo(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new RequestValidationException("capa", "A imagem da capa é obrigatória.");
        }
        if (arquivo.getSize() > LIMITE_ORIGINAL) {
            throw new RequestValidationException("capa", "A imagem original não pode ultrapassar 10 MiB.");
        }
        // O formato real será verificado pelo ImageReader, sem confiar no MIME informado pelo cliente.
    }

    private void validarDimensoes(int largura, int altura) {
        if (largura <= 0 || altura <= 0 || largura > LIMITE_DIMENSAO || altura > LIMITE_DIMENSAO) {
            throw new RequestValidationException("capa", "A imagem não pode ultrapassar 8000 pixels de largura ou altura.");
        }
    }

    private void verificarEncoderWebp() {
        Iterator<javax.imageio.ImageWriter> escritores = ImageIO.getImageWritersByFormatName("webp");
        if (!escritores.hasNext()) {
            log.error("Encoder WebP não encontrado.");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "O processamento de imagens está indisponível.");
        }
        escritores.next().dispose();
    }

    // ==================================================
    // LEITURA, REDIMENSIONAMENTO E COMPRESSÃO
    // ==================================================

    private BufferedImage lerImagem(byte[] bytes) {
        try (ByteArrayInputStream entrada = new ByteArrayInputStream(bytes);
             ImageInputStream stream = ImageIO.createImageInputStream(entrada)) {
            if (stream == null) {
                throw new RequestValidationException("capa", "Não foi possível ler a imagem.");
            }
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(stream);
            if (!leitores.hasNext()) {
                throw new RequestValidationException("capa", "O arquivo enviado não é uma imagem válida.");
            }
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(stream);
                String formato = leitor.getFormatName().toUpperCase(Locale.ROOT);
                if (!FORMATOS.contains(formato)) {
                    throw new RequestValidationException("capa", "Envie uma imagem JPEG, PNG, BMP ou WebP.");
                }
                validarDimensoes(leitor.getWidth(0), leitor.getHeight(0));
                BufferedImage imagem = leitor.read(0);
                if (imagem == null) {
                    throw new RequestValidationException("capa", "O arquivo enviado não é uma imagem válida.");
                }
                return imagem;
            } finally {
                leitor.dispose();
            }
        } catch (IOException e) {
            throw new RequestValidationException("capa", "A imagem está corrompida ou não pôde ser lida.");
        }
    }

    private BufferedImage redimensionar(BufferedImage original) {
        double escala = Math.min(1.0, (double) DIMENSAO_FINAL / Math.max(original.getWidth(), original.getHeight()));
        int largura = Math.max(1, (int) Math.round(original.getWidth() * escala));
        int altura = Math.max(1, (int) Math.round(original.getHeight() * escala));
        BufferedImage imagem = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagem.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, largura, altura);
            g.drawImage(original, 0, 0, largura, altura, null);
        } finally {
            g.dispose();
        }
        return imagem;
    }

    private byte[] comprimir(BufferedImage imagem) throws IOException {
        byte[] menor = null;
        for (double escala : ESCALAS) {
            int largura = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
            int altura = Math.max(1, (int) Math.round(imagem.getHeight() * escala));
            for (double qualidade : QUALIDADES) {
                ByteArrayOutputStream saida = new ByteArrayOutputStream();
                Thumbnails.of(imagem).size(largura, altura)
                        .outputFormat("webp").outputQuality(qualidade).toOutputStream(saida);
                byte[] resultado = saida.toByteArray();
                if (resultado.length <= TAMANHO_ALVO) {
                    return resultado;
                }
                if (menor == null || resultado.length < menor.length) {
                    menor = resultado;
                }
            }
        }
        if (menor != null && menor.length <= LIMITE_FINAL) {
            return menor;
        }
        throw new RequestValidationException("capa", "Não foi possível reduzir a imagem para no máximo 2 MiB.");
    }

    // ==================================================
    // SUPABASE STORAGE
    // ==================================================

    private String armazenar(String caminho, byte[] imagemWebp, boolean sobrescrever) {
        HttpRequest request = criarRequisicao(prefixoObjeto() + caminho)
                .header("Content-Type", "image/webp")
                .header("Cache-Control", "max-age=60")
                .header("x-upsert", Boolean.toString(sobrescrever))
                .POST(HttpRequest.BodyPublishers.ofByteArray(imagemWebp))
                .build();
        validarResposta(executarRequisicao(request), "armazenar", caminho);
        return prefixoPublico() + caminho;
    }

    private HttpRequest.Builder criarRequisicao(String endereco) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(endereco))
                .timeout(Duration.ofSeconds(30))
                .header("apikey", serviceKey);
        if (!serviceKey.startsWith("sb_secret_")) {
            builder.header("Authorization", "Bearer " + serviceKey);
        }
        return builder;
    }

    private int executarRequisicao(HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (IOException e) {
            log.error("Falha de comunicação com o Supabase: {}", e.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "O serviço de armazenamento está indisponível.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "A operação de armazenamento foi interrompida.");
        }
    }

    private void validarResposta(int status, String operacao, String caminho) {
        if (status < 200 || status >= 300) {
            log.error("Falha ao {} capa no Supabase. HTTP {}. Objeto: {}", operacao, status, caminho);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Não foi possível " + operacao + " a capa.");
        }
    }

    // ==================================================
    // SLUG E CAMINHOS
    // ==================================================

    private String gerarSlug(String titulo) {
        if (titulo == null || titulo.isBlank()) {
            throw new RequestValidationException("titulo", "O título do livro é obrigatório.");
        }
        String slug = Normalizer.normalize(titulo, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? "livro" : slug;
    }

    private String gerarCaminho(String titulo, Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("O livro deve possuir um ID válido antes do upload.");
        }
        return gerarSlug(titulo) + "-" + id + "/capa.webp";
    }

    private String prefixoPublico() {
        return supabaseUrl + "/storage/v1/object/public/" + bucket + "/";
    }

    private String prefixoObjeto() {
        return supabaseUrl + "/storage/v1/object/" + bucket + "/";
    }

    private String extrairCaminho(String urlCapa) {
        String caminho;
        if (urlCapa.startsWith(prefixoPublico())) {
            caminho = urlCapa.substring(prefixoPublico().length());
        } else if (urlCapa.startsWith("capas/")
                && CAMINHO_LEGADO.matcher(urlCapa.substring("capas/".length())).matches()) {
            caminho = urlCapa.substring("capas/".length());
        } else {
            throw new RequestValidationException("capa", "URL da capa não pertence ao armazenamento configurado.");
        }
        if (!CAMINHO_CAPA.matcher(caminho).matches() && !CAMINHO_LEGADO.matcher(caminho).matches()) {
            throw new RequestValidationException("capa", "Caminho de capa inválido.");
        }
        return caminho;
    }
}
