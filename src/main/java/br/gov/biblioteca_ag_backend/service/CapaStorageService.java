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

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.UUID;

@Service
public class CapaStorageService {

    private static final Logger log = LoggerFactory.getLogger(CapaStorageService.class);

    private static final long LIMITE_FINAL = 2L * 1024 * 1024;

    private static final long LIMITE_ORIGINAL = 10L * 1024 * 1024;

    private static final int LIMITE_DIMENSAO = 8000;

    private static final String PREFIXO_CAPAS = "capas/";

    private static final double[] ESCALAS = {1.0, 0.85, 0.70, 0.55, 0.40, 0.25, 0.15};

    private static final double[] QUALIDADES = {0.85, 0.70, 0.55, 0.40, 0.30, 0.20};

    private final Path diretorio;

    public CapaStorageService(@Value("${app.upload.capas-dir}") String diretorio) {
        this.diretorio = Path.of(diretorio).toAbsolutePath().normalize();
    }

    public String salvar(MultipartFile arquivo) {

        validarArquivo(arquivo);

        try {

            BufferedImage imagem = lerImagem(arquivo.getBytes());

            verificarEncoderWebp();

            byte[] imagemWebp = comprimir(imagem);

            return armazenar(imagemWebp);

        } catch (IOException e) {

            log.error("Falha ao processar ou armazenar capa.", e);

            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erro ao processar ou salvar a capa.", e);
        }
    }

    public void excluir(String caminhoRelativo) {

        Path arquivo = resolverCaminho(caminhoRelativo);

        try {

            Files.deleteIfExists(arquivo);

        } catch (IOException e) {

            log.error("Falha ao excluir a capa: {}", caminhoRelativo, e);

            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível excluir a capa.", e);
        }
    }

    // ==================================================
    // VALIDAÇÕES
    // ==================================================

    private void validarArquivo(MultipartFile arquivo) {

        if (arquivo == null || arquivo.isEmpty()) {
            throw new RequestValidationException(
                    "capa",
                    "A imagem da capa é obrigatória."
            );
        }

        if (arquivo.getSize() > LIMITE_ORIGINAL) {
            throw new RequestValidationException(
                    "capa",
                    "A imagem original não pode ultrapassar 10 MiB."
            );
        }

        String tipo = arquivo.getContentType();

        if (tipo == null
                || !(tipo.equalsIgnoreCase("image/jpeg")
                || tipo.equalsIgnoreCase("image/webp"))) {

            throw new RequestValidationException(
                    "capa",
                    "Envie uma imagem JPEG ou WebP."
            );
        }
    }

    private void validarDimensoes(int largura, int altura) {

        if (largura <= 0 || altura <= 0 || largura > LIMITE_DIMENSAO || altura > LIMITE_DIMENSAO) {

            throw new RequestValidationException("capa", "A imagem deve possuir dimensões válidas e não pode " + "ultrapassar 8000 pixels de largura ou altura.");
        }
    }

    private void verificarEncoderWebp() {

        if (!ImageIO.getImageWritersByFormatName("webp").hasNext()) {

            log.error("Encoder WebP não encontrado.");

            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "O processamento de imagens está indisponível.");
        }
    }

    // ==================================================
    // LEITURA E COMPRESSÃO
    // ==================================================

    private BufferedImage lerImagem(byte[] bytes) {

        try (
                ByteArrayInputStream entrada =
                        new ByteArrayInputStream(bytes);

                ImageInputStream stream =
                        ImageIO.createImageInputStream(entrada)
        ) {

            if (stream == null) {
                throw new RequestValidationException(
                        "capa",
                        "Não foi possível ler a imagem."
                );
            }

            Iterator<ImageReader> leitores =
                    ImageIO.getImageReaders(stream);

            if (!leitores.hasNext()) {
                throw new RequestValidationException(
                        "capa",
                        "O arquivo enviado não é uma imagem válida."
                );
            }

            ImageReader leitor = leitores.next();

            try {

                leitor.setInput(stream);

                String formato = leitor.getFormatName();

                if (!(formato.equalsIgnoreCase("JPEG")
                        || formato.equalsIgnoreCase("JPG")
                        || formato.equalsIgnoreCase("WEBP"))) {

                    throw new RequestValidationException(
                            "capa",
                            "O formato real da imagem deve ser JPEG ou WebP."
                    );
                }

                validarDimensoes(
                        leitor.getWidth(0),
                        leitor.getHeight(0)
                );

                BufferedImage imagem = leitor.read(0);

                if (imagem == null) {
                    throw new RequestValidationException(
                            "capa",
                            "O arquivo enviado não é uma imagem válida."
                    );
                }

                return imagem;

            } finally {
                leitor.dispose();
            }

        } catch (IOException e) {

            throw new RequestValidationException(
                    "capa",
                    "A imagem está corrompida ou não pôde ser lida."
            );
        }
    }

    private byte[] comprimir(BufferedImage imagem) throws IOException {

        for (double escala : ESCALAS) {

            for (double qualidade : QUALIDADES) {

                ByteArrayOutputStream saida = new ByteArrayOutputStream();

                Thumbnails.of(imagem).scale(escala).outputFormat("webp").outputQuality(qualidade).toOutputStream(saida);

                byte[] resultado = saida.toByteArray();

                if (resultado.length <= LIMITE_FINAL) {
                    return resultado;
                }
            }
        }

        throw new RequestValidationException("capa", "Não foi possível reduzir a imagem para no máximo 2 MiB.");
    }

    // ==================================================
    // ARMAZENAMENTO
    // ==================================================

    private String armazenar(byte[] imagemWebp) throws IOException {

        Files.createDirectories(diretorio);

        String caminhoRelativo = PREFIXO_CAPAS + UUID.randomUUID() + ".webp";

        Path destino = resolverCaminho(caminhoRelativo);

        Path temporario = Files.createTempFile(diretorio, "capa-", ".tmp");

        try {

            Files.write(temporario, imagemWebp);

            Files.move(temporario, destino);

            return caminhoRelativo;

        } finally {

            try {
                Files.deleteIfExists(temporario);

            } catch (IOException e) {

                log.warn("Não foi possível excluir o arquivo temporário.", e);
            }
        }
    }

    private Path resolverCaminho(String caminhoRelativo) {

        if (caminhoRelativo == null || !caminhoRelativo.matches("capas/[0-9a-fA-F]{8}-" + "[0-9a-fA-F]{4}-" + "[0-9a-fA-F]{4}-" + "[0-9a-fA-F]{4}-" + "[0-9a-fA-F]{12}\\.webp")) {

            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Caminho de capa inválido.");
        }

        String nomeArquivo = caminhoRelativo.substring(PREFIXO_CAPAS.length());

        Path arquivo = diretorio.resolve(nomeArquivo).normalize();

        if (!arquivo.startsWith(diretorio)) {

            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Caminho de arquivo inválido.");
        }

        return arquivo;
    }
}