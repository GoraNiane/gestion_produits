package com.projet.tp_test.controller;

import com.projet.tp_test.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
public class CustomErrorController implements ErrorController {

    @RequestMapping("/error")
    public ResponseEntity<ErrorResponse> handleError(HttpServletRequest request) {
        Object statusAttr = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int statusCode = HttpStatus.INTERNAL_SERVER_ERROR.value();
        if (statusAttr instanceof Integer code) {
            statusCode = code;
        } else if (statusAttr != null) {
            try {
                statusCode = Integer.parseInt(statusAttr.toString());
            } catch (NumberFormatException ignored) {
            }
        }

        HttpStatus httpStatus = HttpStatus.resolve(statusCode);
        String message = switch (statusCode) {
            case 400 -> "Requête invalide";
            case 401 -> "Authentification requise ou token invalide";
            case 403 -> "Accès interdit";
            case 404 -> "Ressource introuvable";
            case 409 -> "Conflit de données";
            default -> "Erreur interne du serveur";
        };

        int effectiveStatus = httpStatus != null ? httpStatus.value() : 500;
        return ResponseEntity.status(effectiveStatus).body(new ErrorResponse(effectiveStatus, message));
    }
}
