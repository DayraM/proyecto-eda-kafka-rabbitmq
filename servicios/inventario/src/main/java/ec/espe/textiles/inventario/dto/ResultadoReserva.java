package ec.espe.textiles.inventario.dto;

import java.util.UUID;

// Respuesta de Inventario. estado: RESERVADO, RECHAZADO o LIBERADO
public record ResultadoReserva(UUID transactionId, String productoId, String estado, String motivo) {
}
