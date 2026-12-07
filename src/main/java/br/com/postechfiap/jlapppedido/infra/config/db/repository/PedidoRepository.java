package br.com.postechfiap.jlapppedido.infra.config.db.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import br.com.postechfiap.jlapppedido.domain.enums.Estado;
import br.com.postechfiap.jlapppedido.domain.enums.StatusPagamento;
import br.com.postechfiap.jlapppedido.infra.config.db.schema.PedidoSchema;

@Repository
public interface PedidoRepository extends JpaRepository<PedidoSchema, Long> {

  Optional<PedidoSchema> findByNumeroPedido(String numero_pedido);

  List<PedidoSchema> findByStatusPagamentoAndEstadoAndEnviadoCozinhaFalse(
      StatusPagamento statusPagamento, Estado estado);

  List<PedidoSchema> findByEstadoNot(Estado estado);

  // Update condicional: só uma réplica consegue marcar (retorna 1); as outras recebem 0.
  @Transactional
  @Modifying
  @Query("update pedidos p set p.enviadoCozinha = true where p.id = :id and p.enviadoCozinha = false")
  int marcarEnviadoCozinhaSeNaoEnviado(@Param("id") Long id);

  @Transactional
  @Modifying
  @Query("update pedidos p set p.enviadoCozinha = :enviado where p.id = :id")
  int atualizarEnviadoCozinha(@Param("id") Long id, @Param("enviado") boolean enviado);

}
