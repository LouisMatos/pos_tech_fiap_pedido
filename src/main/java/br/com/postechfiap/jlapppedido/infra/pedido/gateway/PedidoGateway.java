package br.com.postechfiap.jlapppedido.infra.pedido.gateway;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import br.com.postechfiap.jlapppedido.domain.enums.Estado;
import br.com.postechfiap.jlapppedido.domain.enums.StatusPagamento;
import br.com.postechfiap.jlapppedido.shared.utils.Pagina;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import br.com.postechfiap.jlapppedido.domain.pedido.gateway.IPedidoGateway;
import br.com.postechfiap.jlapppedido.domain.pedido.mapper.PedidoMapper;
import br.com.postechfiap.jlapppedido.domain.pedido.model.Pedido;
import br.com.postechfiap.jlapppedido.infra.config.db.repository.PedidoRepository;
import br.com.postechfiap.jlapppedido.infra.config.db.schema.PedidoSchema;
import br.com.postechfiap.jlapppedido.shared.logger.log.Logger;

@Component
public class PedidoGateway implements IPedidoGateway {

  @Autowired
  private PedidoRepository pedidoRepository;

  @Autowired
  private Logger log;

  @Override
  public Pedido inserir(Pedido pedido) {
    PedidoSchema pedidoSchema = pedidoRepository.save(PedidoMapper.toPedidoSchema(pedido));
    log.info("Cadastrando novo pedido na base de dados!");
    return PedidoMapper.toDomain(pedidoSchema);
  }

  @Override
  public Pagina<Pedido> buscarTodos(int pagina, int tamanho) {
    log.info("Buscando pedidos (página {}, tamanho {}) na base de dados!", pagina, tamanho);
    // mais recentes primeiro
    Sort ordem = Sort.by(Sort.Direction.DESC, "id");
    Page<PedidoSchema> page = pedidoRepository.findAll(PageRequest.of(pagina, tamanho, ordem));
    return new Pagina<>(page.getContent().stream().map(PedidoMapper::toDomain).toList(), pagina,
        tamanho, page.getTotalElements());
  }

  @Override
  public List<Pedido> buscarPagosNaoEnviadosCozinha() {
    return pedidoRepository
        .findByStatusPagamentoAndEstadoAndEnviadoCozinhaFalse(StatusPagamento.APROVADO,
            Estado.RECEBIDO)
        .stream().map(PedidoMapper::toDomain).toList();
  }

  @Override
  public List<Pedido> buscarNaoFinalizados() {
    return pedidoRepository.findByEstadoNot(Estado.FINALIZADO).stream()
        .map(PedidoMapper::toDomain).toList();
  }

  @Override
  public Optional<Pedido> buscarStatusPagamentoPedido(String numero_pedido) {
    log.info("Buscando o pedido: {} na base de dados!", numero_pedido);
    Optional<PedidoSchema> pedidoSchema = pedidoRepository.findByNumeroPedido(numero_pedido);
    return pedidoSchema.map(schema -> PedidoMapper.toDomain(schema));
  }

  @Override
  public Optional<Pedido> buscaPedidoNumeroPedido(String numero_pedido) {
    log.info("Buscando o pedido: {} na base de dados!", numero_pedido);
    Optional<PedidoSchema> pedidoSchema = pedidoRepository.findByNumeroPedido(numero_pedido);
    return pedidoSchema.map(schema -> PedidoMapper.toDomain(schema));
  }

  @Override
  public Pedido atualizar(Pedido pedido) {
    PedidoSchema pedidoSchema = PedidoMapper.toPedidoSchema(pedido);
    log.info("Alterando pedido na base de dados!");
    return PedidoMapper.toDomain(pedidoRepository.save(pedidoSchema));
  }

  @Override
  public void atualizarEnviadoCozinha(Long id, boolean enviadoCozinha) {
    log.info("Atualizando pedido enviado para cozinha: {}!", id);
    Optional<PedidoSchema> pedidoSchema = pedidoRepository.findById(id);

    pedidoSchema.get().setEnviadoCozinha(enviadoCozinha);

    pedidoRepository.save(pedidoSchema.get());

  }

  @Override
  public boolean reivindicarEnvioCozinha(Long id) {
    return pedidoRepository.marcarEnviadoCozinhaSeNaoEnviado(id) == 1;
  }

}
