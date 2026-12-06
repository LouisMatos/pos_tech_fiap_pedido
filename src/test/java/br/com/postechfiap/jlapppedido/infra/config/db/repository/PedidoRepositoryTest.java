package br.com.postechfiap.jlapppedido.infra.config.db.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import br.com.postechfiap.jlapppedido.infra.config.db.schema.PedidoSchema;

/**
 * Valida a JPQL do claim da cozinha contra um banco real (H2) e a semântica do lock simples entre
 * réplicas: só a primeira marcação afeta a linha.
 */
@DataJpaTest(properties = {"spring.sql.init.mode=never",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"})
class PedidoRepositoryTest {

  @Autowired
  private PedidoRepository pedidoRepository;

  @Autowired
  private TestEntityManager entityManager;

  @Test
  void marcarEnviadoCozinhaSoAfetaQuemChegaPrimeiro() {
    PedidoSchema pedido = new PedidoSchema();
    pedido.setNumeroPedido("CLAIM1");
    Long id = entityManager.persistAndFlush(pedido).getId();

    assertEquals(1, pedidoRepository.marcarEnviadoCozinhaSeNaoEnviado(id));
    assertEquals(0, pedidoRepository.marcarEnviadoCozinhaSeNaoEnviado(id));

    entityManager.clear();
    assertTrue(entityManager.find(PedidoSchema.class, id).isEnviadoCozinha());
  }
}
