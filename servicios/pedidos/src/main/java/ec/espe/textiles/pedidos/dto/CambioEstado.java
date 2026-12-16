package ec.espe.textiles.pedidos.dto;

import jakarta.validation.constraints.NotBlank;

// Estado final que informa el orquestador: COMPLETADO, RECHAZADO, CANCELADO o FALLIDO
public record CambioEstado(@NotBlank String estado) {
}
