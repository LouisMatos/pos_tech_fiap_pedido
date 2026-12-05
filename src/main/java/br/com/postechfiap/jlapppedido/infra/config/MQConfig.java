package br.com.postechfiap.jlapppedido.infra.config;

import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.amqp.RabbitTemplateCustomizer;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologia compartilhada (docs/ai/contratos.md): fila durável com dead-letter para "<fila>.dlq"
 * pela exchange default. Precisa ser idêntica em todo serviço que declara a fila.
 */
@Configuration
public class MQConfig {

  static final String HEADER_CORRELACAO = "X-ReqId";

  @Value("${mq.queues.pedidos}")
  private String pedidoQueue;

  @Value("${mq.queues.statuspedidos}")
  private String statusPedidoQueue;

  @Value("${mq.queues.cozinha}")
  private String cozinhaQueue;

  @Bean
  public Queue pedidoQueue() {
    return filaComDlq(pedidoQueue);
  }

  @Bean
  public Queue pedidoDlq() {
    return QueueBuilder.durable(pedidoQueue + ".dlq").build();
  }

  @Bean
  public Queue statusPedidoQueue() {
    return filaComDlq(statusPedidoQueue);
  }

  @Bean
  public Queue statusPedidoDlq() {
    return QueueBuilder.durable(statusPedidoQueue + ".dlq").build();
  }

  @Bean
  public Queue cozinhaQueue() {
    return filaComDlq(cozinhaQueue);
  }

  @Bean
  public Queue cozinhaDlq() {
    return QueueBuilder.durable(cozinhaQueue + ".dlq").build();
  }

  static Queue filaComDlq(String nome) {
    return QueueBuilder.durable(nome).deadLetterExchange("").deadLetterRoutingKey(nome + ".dlq")
        .build();
  }

  // Correlation id do MDC vai no header da mensagem publicada.
  @Bean
  RabbitTemplateCustomizer correlacaoNaPublicacao() {
    return template -> template.addBeforePublishPostProcessors(MQConfig::copiarCorrelacaoDoMdc);
  }

  // Mesma configuração do Boot (retry, prefetch, ack) + header de correlação no MDC ao consumir.
  @Bean
  SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
      SimpleRabbitListenerContainerFactoryConfigurer configurer,
      ConnectionFactory connectionFactory) {
    SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
    configurer.configure(factory, connectionFactory);
    factory.setAfterReceivePostProcessors(MQConfig::copiarCorrelacaoParaMdc);
    return factory;
  }

  static Message copiarCorrelacaoDoMdc(Message message) {
    String id = MDC.get(HEADER_CORRELACAO);
    if (id != null) {
      message.getMessageProperties().setHeader(HEADER_CORRELACAO, id);
    }
    return message;
  }

  static Message copiarCorrelacaoParaMdc(Message message) {
    Object id = message.getMessageProperties().getHeader(HEADER_CORRELACAO);
    if (id != null) {
      MDC.put(HEADER_CORRELACAO, id.toString());
    } else {
      MDC.remove(HEADER_CORRELACAO);
    }
    return message;
  }
}
