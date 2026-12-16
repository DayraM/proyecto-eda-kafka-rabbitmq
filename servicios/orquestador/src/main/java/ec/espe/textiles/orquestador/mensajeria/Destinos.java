package ec.espe.textiles.orquestador.mensajeria;

// Nombres de los canales de mensajes. Son los mismos en los dos brokers:
// en Kafka son temas (topics) y en RabbitMQ son colas (queues).
public final class Destinos {
    public static final String PEDIDO_CREADO        = "pedido.creado";         // Pedidos -> Orquestador
    public static final String INVENTARIO_RESERVAR  = "inventario.reservar";   // Orquestador -> Inventario
    public static final String INVENTARIO_LIBERAR   = "inventario.liberar";    // Orquestador -> Inventario (compensación)
    public static final String INVENTARIO_RESPUESTA = "inventario.respuesta";  // Inventario -> Orquestador
    public static final String COBRANZA_COBRAR      = "cobranza.cobrar";       // Orquestador -> Cobranza
    public static final String COBRANZA_RESPUESTA   = "cobranza.respuesta";    // Cobranza -> Orquestador
    public static final String PEDIDO_ESTADO        = "pedido.estado";         // Orquestador -> Pedidos

    private Destinos() { }
}
