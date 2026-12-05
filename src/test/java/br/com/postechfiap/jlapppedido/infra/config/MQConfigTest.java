package br.com.postechfiap.jlapppedido.infra.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;

class MQConfigTest {

  @AfterEach
  void limparMdc() {
    MDC.clear();
  }

  @Test
  void filaComDlqSegueATopologiaDoContrato() {
    Queue fila = MQConfig.filaComDlq("pedidos-mq");

    assertTrue(fila.isDurable());
    assertEquals("", fila.getArguments().get("x-dead-letter-exchange"));
    assertEquals("pedidos-mq.dlq", fila.getArguments().get("x-dead-letter-routing-key"));
  }

  @Test
  void correlacaoVaiDoMdcParaOHeaderEVolta() {
    MDC.put(MQConfig.HEADER_CORRELACAO, "abc123");
    Message msg = MQConfig.copiarCorrelacaoDoMdc(new Message(new byte[0], new MessageProperties()));
    MDC.clear();

    MQConfig.copiarCorrelacaoParaMdc(msg);

    assertEquals("abc123", msg.getMessageProperties().getHeader(MQConfig.HEADER_CORRELACAO));
    assertEquals("abc123", MDC.get(MQConfig.HEADER_CORRELACAO));
  }

  @Test
  void mensagemSemHeaderLimpaOMdc() {
    MDC.put(MQConfig.HEADER_CORRELACAO, "de-outra-mensagem");

    MQConfig.copiarCorrelacaoParaMdc(new Message(new byte[0], new MessageProperties()));

    assertNull(MDC.get(MQConfig.HEADER_CORRELACAO));
  }

  @Test
  void semCorrelacaoNoMdcNaoPoeHeader() {
    Message msg = MQConfig.copiarCorrelacaoDoMdc(new Message(new byte[0], new MessageProperties()));

    assertNull(msg.getMessageProperties().getHeader(MQConfig.HEADER_CORRELACAO));
  }
}
