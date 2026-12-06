package br.com.postechfiap.jlapppedido.domain.pedido.gateway;

import java.util.List;
import java.util.Optional;
import br.com.postechfiap.jlapppedido.shared.utils.Pagina;
import br.com.postechfiap.jlapppedido.domain.pedido.model.Pedido;

public interface IPedidoGateway {

  public Pedido inserir(Pedido pedido);

  public Pagina<Pedido> buscarTodos(int pagina, int tamanho);

  // Scheduler da cozinha: APROVADO, RECEBIDO e ainda não enviado
  public List<Pedido> buscarPagosNaoEnviadosCozinha();

  public List<Pedido> buscarNaoFinalizados();

  public Optional<Pedido> buscarStatusPagamentoPedido(String numero_pedido);

  public Optional<Pedido> buscaPedidoNumeroPedido(String numeroPedido);

  public Pedido atualizar(Pedido pedido);

  void atualizarEnviadoCozinha(Long id, boolean enviadoCozinha);

  // true só para quem marcou o envio primeiro (pedido ainda não enviado à cozinha)
  boolean reivindicarEnvioCozinha(Long id);

}
