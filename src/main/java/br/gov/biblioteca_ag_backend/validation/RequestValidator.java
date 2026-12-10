package br.gov.biblioteca_ag_backend.validation;

import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;

import jakarta.validation.Validator;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@Component
public class RequestValidator {

    private final Validator validator;

    public RequestValidator(Validator validator) {
        this.validator = validator;
    }

    public <T> void validar(T dto) {
        validar(dto, null, false, "capa");
    }

    public <T> void validar(T dto, MultipartFile capa, boolean capaObrigatoria, String nomeCampoArquivo) {

        Map<String, String> errors = new HashMap<>();

        validarDTO(dto, errors);

        validarArquivo(capa, capaObrigatoria, nomeCampoArquivo, errors);

        if (!errors.isEmpty()) {
            throw new RequestValidationException(errors);
        }
    }

    private <T> void validarDTO(T dto, Map<String, String> errors) {

        if (dto == null) {
            errors.put("dados", "Os dados são obrigatórios.");
            return;
        }

        validator.validate(dto).forEach(error -> errors.put(error.getPropertyPath().toString(), error.getMessage()));
    }

    private void validarArquivo(MultipartFile arquivo, boolean obrigatorio, String nomeCampoArquivo, Map<String, String> errors) {

        if (obrigatorio && (arquivo == null || arquivo.isEmpty())) {

            errors.put(nomeCampoArquivo, "O arquivo é obrigatório.");
        }
    }
}