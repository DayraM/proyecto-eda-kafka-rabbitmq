package ec.espe.textiles.pedidos.servicio;

import ec.espe.textiles.pedidos.modelo.Pedido;

// Avisa al orquestador que hay una compra nueva para que inicie la Saga.
// Tiene tres versiones, una por broker: OrquestadorClienteHttp (http),
// mensajeria.KafkaPedidos (kafka) y mensajeria.RabbitPedidos (rabbitmq).
// El comprador recibe su respuesta enseguida ("pedido recibido") y la compra sigue sola;
// si el aviso no se puede enviar, el pedido se cierra como FALLIDO.
public interface OrquestadorCliente {

    void iniciarSaga(Pedido pedido, long inicioMs);
}
