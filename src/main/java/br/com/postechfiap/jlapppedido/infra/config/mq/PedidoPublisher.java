package br.com.postechfiap.jlapppedido.infra.config.mq;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import br.com.postechfiap.jlapppedido.domain.pedido.model.EventoPedido;
import br.com.postechfiap.jlapppedido.domain.pedido.model.EventoPedidoCozinha;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PedidoPublisher {

  static final long TIMEOUT_CONFIRM_MS = 5000;

  private final RabbitTemplate rabbitTemplate;
  private final Queue pedidoQueue;
  private final Queue cozinhaQueue;

  public void send(EventoPedido eventoPedido) throws JsonProcessingException {
    publicar(pedidoQueue.getName(), convertIntoJson(eventoPedido));
  }

  public void sendPedidoCozinha(EventoPedidoCozinha eventoPedidoCozinha)
      throws JsonProcessingException {
    publicar(cozinhaQueue.getName(), convertIntoJson(eventoPedidoCozinha));
  }

  // Publisher confirm (spring.rabbitmq.publisher-confirm-type=simple): nack ou timeout vira
  // exceção para quem chamou, em vez de sucesso silencioso.
  private void publicar(String fila, String json) {
    rabbitTemplate.invoke(ops -> {
      ops.convertAndSend(fila, json);
      ops.waitForConfirmsOrDie(TIMEOUT_CONFIRM_MS);
      return null;
    });
  }

  private String convertIntoJson(Object evento) throws JsonProcessingException {
    ObjectMapper mapper = new ObjectMapper();
    mapper.registerModule(new JavaTimeModule());
    return mapper.writeValueAsString(evento);
  }

}
