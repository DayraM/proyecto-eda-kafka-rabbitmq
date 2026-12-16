package ec.espe.textiles.orquestador.mensajeria;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

// Convierte los mensajes a texto JSON y de vuelta. Los dos brokers transportan
// exactamente el mismo texto, así el tamaño de cada mensaje es igual en ambos.
public final class Json {
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    public static String escribir(Object mensaje) {
        return MAPPER.writeValueAsString(mensaje);
    }

    public static <T> T leer(String texto, Class<T> tipo) {
        return MAPPER.readValue(texto, tipo);
    }

    private Json() { }
}
