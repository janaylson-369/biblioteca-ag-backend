package br.gov.biblioteca_ag_backend.config;

import br.gov.biblioteca_ag_backend.enums.TipoUsuario;
import br.gov.biblioteca_ag_backend.model.Usuario;
import br.gov.biblioteca_ag_backend.repository.UsuarioRepository;

import jakarta.validation.Validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Component
@ConditionalOnProperty(
        name = "app.admin.initial.enabled",
        havingValue = "true"
)
public class AdministradorInitializer implements ApplicationRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    AdministradorInitializer.class
            );

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;

    private final String nome;
    private final String email;
    private final String senha;

    public AdministradorInitializer(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            Validator validator,

            @Value("${app.admin.initial.nome}")
            String nome,

            @Value("${app.admin.initial.email}")
            String email,

            @Value("${app.admin.initial.senha}")
            String senha
    ) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;

        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        if (usuarioRepository.existsByTipoUsuario(
                TipoUsuario.ADMIN
        )) {

            logger.info(
                    "Já existe um administrador cadastrado."
            );

            return;
        }

        validarConfiguracoes();

        if (usuarioRepository.existsByEmail(email)) {

            throw new IllegalStateException(
                    "O e-mail configurado para o administrador inicial já está cadastrado."
            );
        }

        Usuario administrador = new Usuario();

        administrador.setNome(nome);
        administrador.setEmail(email);

        administrador.setSenhaHash(
                passwordEncoder.encode(senha)
        );

        administrador.setTipoUsuario(
                TipoUsuario.ADMIN
        );

        administrador.setAtivo(true);

        usuarioRepository.save(administrador);

        logger.info(
                "Administrador inicial cadastrado com sucesso."
        );
    }

    private void validarConfiguracoes() {

        if (nome == null
                || nome.isBlank()
                || nome.length() > 100) {

            throw new IllegalStateException(
                    "Nome do administrador inicial inválido."
            );
        }

        if (email == null
                || email.isBlank()
                || email.length() > 255
                || !validator.validateValue(
                Usuario.class,
                "email",
                email
        ).isEmpty()) {

            throw new IllegalStateException(
                    "E-mail do administrador inicial inválido."
            );
        }

        if (senha == null
                || senha.isBlank()
                || senha.length() < 12) {

            throw new IllegalStateException(
                    "A senha do administrador inicial deve possuir pelo menos 12 caracteres."
            );
        }

        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalStateException(
                    "A senha do administrador inicial não pode ultrapassar 72 bytes."
            );
        }
    }
}