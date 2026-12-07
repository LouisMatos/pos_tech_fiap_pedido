package br.com.postechfiap.jlapppedido.usecase.pedido;

import br.com.postechfiap.jlapppedido.shared.utils.Pagina;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.fasterxml.jackson.core.JsonProcessingException;
import br.com.postechfiap.jlapppedido.domain.categoria.model.Categoria;
import br.com.postechfiap.jlapppedido.domain.cliente.dto.ClienteDTO;
import br.com.postechfiap.jlapppedido.domain.cliente.model.Cliente;
import br.com.postechfiap.jlapppedido.domain.enums.Estado;
import br.com.postechfiap.jlapppedido.domain.enums.StatusPagamento;
import br.com.postechfiap.jlapppedido.domain.pedido.dto.ItemPedidoDTO;
import br.com.postechfiap.jlapppedido.domain.pedido.dto.PedidoAcompanhamentoDTO;
import br.com.postechfiap.jlapppedido.domain.pedido.dto.PedidoDTO;
import br.com.postechfiap.jlapppedido.domain.pedido.dto.StatusPedidoDTO;
import br.com.postechfiap.jlapppedido.domain.pedido.gateway.IPedidoGateway;
import br.com.postechfiap.jlapppedido.domain.pedido.model.ItemPedido;
import br.com.postechfiap.jlapppedido.domain.pedido.model.Pedido;
import br.com.postechfiap.jlapppedido.domain.produto.dto.ProdutoDTO;
import br.com.postechfiap.jlapppedido.domain.produto.model.Produto;
import br.com.postechfiap.jlapppedido.infra.config.mq.PedidoPublisher;
import br.com.postechfiap.jlapppedido.shared.exception.NotFoundException;
import br.com.postechfiap.jlapppedido.shared.logger.log.Logger;
import br.com.postechfiap.jlapppedido.usecase.cliente.ClienteUseCase;
import br.com.postechfiap.jlapppedido.usecase.produto.ProdutoUseCase;

public class PedidoUseCaseTest {

  @InjectMocks
  private PedidoUseCase pedidoUseCase;

  @Mock
  private IPedidoGateway pedidoGateway;

  @Mock
  private ClienteUseCase clienteUseCase;

  @Mock
  private ProdutoUseCase produtoUseCase;

  @Mock
  private ItemPedidoUseCase itemPedidoUseCase;

  @Mock
  private Logger log;

  @Mock
  private PedidoPublisher pedidoPublisher;

  @BeforeEach
  public void setup() {
    MockitoAnnotations.openMocks(this);
  }

  @Test
  public void buscarTodosDevolvePaginaComItensDeCadaPedido() {
    Pedido pedido1 = new Pedido();
    Pedido pedido2 = new Pedido();
    when(pedidoGateway.buscarTodos(0, 20))
        .thenReturn(new Pagina<>(Arrays.asList(pedido1, pedido2), 0, 20, 2));

    Pagina<PedidoDTO> result = pedidoUseCase.buscarTodos(0, 20);

    assertEquals(2, result.itens().size());
    assertEquals(2, result.total());
    // itens são ligados por pedidoid (a coleção JPA vem vazia): uma busca por pedido da página
    verify(itemPedidoUseCase, times(2)).buscarItemPedido(any());
  }

  @Test
  public void buscarTodosAjustaPaginaETamanhoForaDosLimites() {
    when(pedidoGateway.buscarTodos(0, 100))
        .thenReturn(new Pagina<>(Collections.emptyList(), 0, 100, 0));

    Pagina<PedidoDTO> result = pedidoUseCase.buscarTodos(-3, 500);

    assertEquals(100, result.tamanho());
    verify(pedidoGateway).buscarTodos(0, 100);
  }

  @Test
  public void buscarTodosReturnsEmptyPageWhenNoPedidos() {
    when(pedidoGateway.buscarTodos(0, 20))
        .thenReturn(new Pagina<>(Collections.emptyList(), 0, 20, 0));

    Pagina<PedidoDTO> result = pedidoUseCase.buscarTodos(0, 20);

    assertEquals(0, result.itens().size());
  }

  @Test
  public void buscarStatusPagamentoPedidoReturnsStatusWhenPedidoExists() {
    String numero_pedido = "123456";
    Pedido pedido = new Pedido();
    pedido.setNumeroPedido(numero_pedido);
    when(pedidoGateway.buscarStatusPagamentoPedido(numero_pedido)).thenReturn(Optional.of(pedido));

    StatusPedidoDTO result = pedidoUseCase.buscarStatusPagamentoPedido(numero_pedido);

    assertEquals(numero_pedido, result.getNumeroPedido());
    verify(pedidoGateway, times(1)).buscarStatusPagamentoPedido(numero_pedido);
  }

  @Test
  public void buscarStatusPagamentoPedidoThrowsExceptionWhenPedidoDoesNotExist() {
    String numero_pedido = "123456";
    when(pedidoGateway.buscarStatusPagamentoPedido(numero_pedido)).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class,
        () -> pedidoUseCase.buscarStatusPagamentoPedido(numero_pedido));
    verify(pedidoGateway, times(1)).buscarStatusPagamentoPedido(numero_pedido);
  }

  @Test
  public void inserirReturnsPedidoWhenValid() {
    PedidoDTO pedidoDTO = createFakePedidoDTO();
    Pedido pedido = createFakePedido();
    when(pedidoGateway.inserir(any())).thenReturn(pedido);
    when(produtoUseCase.buscarProdutoPorId(any()))
        .thenReturn(pedidoDTO.getItemPedidoDTOs().get(0).getProdutoDTO());
    when(itemPedidoUseCase.inserir(any())).thenReturn(pedidoDTO.getItemPedidoDTOs());
    when(itemPedidoUseCase.buscarItemPedido(any())).thenReturn(pedidoDTO.getItemPedidoDTOs());

    PedidoDTO result = pedidoUseCase.inserir(pedidoDTO);

    // assertEquals(pedidoDTO, result);
    verify(pedidoGateway, times(2)).inserir(any());
    verify(clienteUseCase, times(1)).buscarClientePorCpf(any());
    verify(produtoUseCase, times(pedidoDTO.getItemPedidoDTOs().size())).buscarProdutoPorId(any());
    verify(itemPedidoUseCase, times(1)).inserir(any());
  }

  @Test
  public void inserirReturnsPedidoWithoutClienteWhenCpfIsBlank() {
    PedidoDTO pedidoDTO = createFakePedidoDTO();
    pedidoDTO.getClienteDTO().setCpf("");
    Pedido pedido = createFakePedido();
    pedido.getCliente().setCpf("");
    when(pedidoGateway.inserir(any())).thenReturn(pedido);
    when(produtoUseCase.buscarProdutoPorId(any()))
        .thenReturn(pedidoDTO.getItemPedidoDTOs().get(0).getProdutoDTO());
    when(itemPedidoUseCase.inserir(any())).thenReturn(pedidoDTO.getItemPedidoDTOs());
    when(itemPedidoUseCase.buscarItemPedido(any())).thenReturn(pedidoDTO.getItemPedidoDTOs());

    PedidoDTO result = pedidoUseCase.inserir(pedidoDTO);

    // assertEquals(pedidoDTO, result);
    verify(pedidoGateway, times(2)).inserir(any());
    verify(clienteUseCase, times(0)).buscarClientePorCpf(any());
    verify(produtoUseCase, times(pedidoDTO.getItemPedidoDTOs().size())).buscarProdutoPorId(any());
    verify(itemPedidoUseCase, times(1)).inserir(any());
  }

  @Test
  @DisplayName("Should find order by order number")
  void shouldFindOrderByOrderNumber() {
    String numeroPedido = "123456";
    Pedido pedido = new Pedido();
    pedido.setNumeroPedido(numeroPedido);
    when(pedidoGateway.buscaPedidoNumeroPedido(numeroPedido)).thenReturn(Optional.of(pedido));

    PedidoDTO result = pedidoUseCase.buscaPedidoNumeroPedido(numeroPedido);

    assertEquals(numeroPedido, result.getNumeroPedido());
  }

  @Test
  @DisplayName("Should throw exception when order number not found")
  void shouldThrowExceptionWhenOrderNumberNotFound() {
    String numeroPedido = "123456";
    when(pedidoGateway.buscaPedidoNumeroPedido(numeroPedido)).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class,
        () -> pedidoUseCase.buscaPedidoNumeroPedido(numeroPedido));
  }

  @Test
  @DisplayName("Should update order")
  void shouldUpdateOrder() {
    String numeroPedido = "123456";
    PedidoDTO pedidoDTO = new PedidoDTO();
    pedidoDTO.setNumeroPedido(numeroPedido);
    Pedido pedido = new Pedido();
    pedido.setNumeroPedido(numeroPedido);
    when(pedidoGateway.buscaPedidoNumeroPedido(numeroPedido)).thenReturn(Optional.of(pedido));
    when(pedidoGateway.atualizar(any(Pedido.class))).thenReturn(pedido);

    PedidoDTO result = pedidoUseCase.atualizar(pedidoDTO, numeroPedido);

    assertEquals(numeroPedido, result.getNumeroPedido());
  }

  @Test
  @DisplayName("Should update order payment status")
  void shouldUpdateOrderPaymentStatus() {
    String numeroPedido = "123456";
    PedidoDTO pedidoDTO = createFakePedidoDTO();
    pedidoDTO.setNumeroPedido(numeroPedido);
    Pedido pedido = createFakePedido();
    pedido.setNumeroPedido(numeroPedido);
    when(pedidoGateway.buscaPedidoNumeroPedido(numeroPedido)).thenReturn(Optional.of(pedido));
    when(pedidoGateway.atualizar(any(Pedido.class))).thenReturn(pedido);

    PedidoDTO result = pedidoUseCase.atualizarStatusPagamento(numeroPedido,
        StatusPagamento.APROVADO, Estado.PRONTO);

    assertEquals(numeroPedido, result.getNumeroPedido());
    assertEquals(StatusPagamento.APROVADO, result.getStatusPagamento());
    assertEquals(Estado.RECEBIDO, result.getEstado());
  }

  @Test
  @DisplayName("Should process paid orders")
  void shouldProcessPaidOrders() throws JsonProcessingException {
    PedidoDTO pedidoDTO = createFakePedidoDTO();
    pedidoDTO.setStatusPagamento(StatusPagamento.APROVADO);
    pedidoDTO.setEstado(Estado.RECEBIDO);
    pedidoDTO.setEnviadoCozinha(false);
    when(pedidoGateway.buscarPagosNaoEnviadosCozinha())
        .thenReturn(Arrays.asList(createFakePedido()));
    when(itemPedidoUseCase.buscarItemPedido(anyLong()))
        .thenReturn(Arrays.asList(new ItemPedidoDTO()));
    when(itemPedidoUseCase.buscarItemPedido(anyLong()))
        .thenReturn(Arrays.asList(new ItemPedidoDTO()));
    when(pedidoGateway.reivindicarEnvioCozinha(any())).thenReturn(true);
    doNothing().when(pedidoPublisher).sendPedidoCozinha(any());

    pedidoUseCase.processarPedidosPagos();

    verify(pedidoPublisher, times(1)).sendPedidoCozinha(any());
  }

  @Test
  @DisplayName("Scheduler não publica pedido já reivindicado por outra réplica")
  void processarPedidosPagosNaoPublicaQuandoOutraReplicaReivindicou()
      throws JsonProcessingException {
    when(pedidoGateway.buscarPagosNaoEnviadosCozinha())
        .thenReturn(Arrays.asList(createFakePedidoPagoNaoEnviado()));
    when(itemPedidoUseCase.buscarItemPedido(anyLong()))
        .thenReturn(Arrays.asList(new ItemPedidoDTO()));
    when(pedidoGateway.reivindicarEnvioCozinha(any())).thenReturn(false);

    pedidoUseCase.processarPedidosPagos();

    verify(pedidoPublisher, never()).sendPedidoCozinha(any());
  }

  @Test
  @DisplayName("Scheduler devolve a flag quando a publicação falha")
  void processarPedidosPagosDevolveFlagQuandoPublicacaoFalha() throws JsonProcessingException {
    Pedido pedido = createFakePedidoPagoNaoEnviado();
    when(pedidoGateway.buscarPagosNaoEnviadosCozinha()).thenReturn(Arrays.asList(pedido));
    when(itemPedidoUseCase.buscarItemPedido(anyLong()))
        .thenReturn(Arrays.asList(new ItemPedidoDTO()));
    when(pedidoGateway.reivindicarEnvioCozinha(any())).thenReturn(true);
    doThrow(new IllegalStateException("broker fora")).when(pedidoPublisher)
        .sendPedidoCozinha(any());

    pedidoUseCase.processarPedidosPagos();

    verify(pedidoGateway).atualizarEnviadoCozinha(pedido.getId(), false);
  }

  @Test
  @DisplayName("Status da fila não faz o estado regredir")
  void atualizarStatusPagamentoIgnoraEstadoQueRegride() {
    Pedido pedido = createFakePedido();
    pedido.setEstado(Estado.EM_PREPARACAO);
    when(pedidoGateway.buscaPedidoNumeroPedido("N1")).thenReturn(Optional.of(pedido));
    when(pedidoGateway.atualizar(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

    PedidoDTO result =
        pedidoUseCase.atualizarStatusPagamento("N1", StatusPagamento.APROVADO, Estado.RECEBIDO);

    assertEquals(Estado.EM_PREPARACAO, result.getEstado());
    assertEquals(StatusPagamento.APROVADO, result.getStatusPagamento());
  }

  @Test
  @DisplayName("Status da fila não zera enviadoCozinha")
  void atualizarStatusPagamentoPreservaEnviadoCozinha() {
    Pedido pedido = createFakePedido();
    pedido.setEnviadoCozinha(true);
    when(pedidoGateway.buscaPedidoNumeroPedido("N1")).thenReturn(Optional.of(pedido));
    when(pedidoGateway.atualizar(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

    PedidoDTO result =
        pedidoUseCase.atualizarStatusPagamento("N1", StatusPagamento.APROVADO, Estado.RECEBIDO);

    assertTrue(result.isEnviadoCozinha());
  }

  @Test
  @DisplayName("PUT do pedido não zera enviadoCozinha")
  void atualizarPreservaEnviadoCozinhaDoBanco() {
    Pedido noBanco = createFakePedido();
    noBanco.setEnviadoCozinha(true);
    when(pedidoGateway.buscaPedidoNumeroPedido("N1")).thenReturn(Optional.of(noBanco));
    when(pedidoGateway.atualizar(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
    PedidoDTO corpo = createFakePedidoDTO();
    corpo.setEnviadoCozinha(false);

    PedidoDTO result = pedidoUseCase.atualizar(corpo, "N1");

    assertTrue(result.isEnviadoCozinha());
  }

  private Pedido createFakePedidoPagoNaoEnviado() {
    Pedido pedido = createFakePedido();
    pedido.setStatusPagamento(StatusPagamento.APROVADO);
    pedido.setEstado(Estado.RECEBIDO);
    pedido.setEnviadoCozinha(false);
    return pedido;
  }

  @Test
  @DisplayName("Should return all orders for tracking")
  void shouldReturnAllOrdersForTracking() {
    when(pedidoGateway.buscarNaoFinalizados()).thenReturn(Arrays.asList(createFakePedido()));

    List<PedidoAcompanhamentoDTO> result = pedidoUseCase.buscarPedidosAcompanhamento();

    assertFalse(result.isEmpty());
  }

  @Test
  @DisplayName("Should return empty list when no orders for tracking")
  void shouldReturnEmptyListWhenNoOrdersForTracking() {
    when(pedidoGateway.buscarNaoFinalizados()).thenReturn(Collections.emptyList());

    List<PedidoAcompanhamentoDTO> result = pedidoUseCase.buscarPedidosAcompanhamento();

    assertTrue(result.isEmpty());
  }


  private PedidoDTO createFakePedidoDTO() {
    PedidoDTO pedidoDTO = new PedidoDTO();
    pedidoDTO.setId(1L);
    pedidoDTO.setNumeroPedido("123456");
    pedidoDTO.setValorPedido(new BigDecimal("100.00"));
    pedidoDTO.setStatusPagamento(StatusPagamento.APROVADO);
    pedidoDTO.setEstado(Estado.RECEBIDO);
    pedidoDTO.setDataPedido(LocalDateTime.parse("2024-05-16T08:47:35.446518200"));
    pedidoDTO.setEnviadoCozinha(false);

    ClienteDTO clienteDTO = new ClienteDTO();
    clienteDTO.setId(1L);
    clienteDTO.setCpf("123.456.789-00");
    clienteDTO.setNome("Test User");
    clienteDTO.setEmail("teste@teste.com");
    pedidoDTO.setClienteDTO(clienteDTO);

    ItemPedidoDTO itemPedidoDTO = new ItemPedidoDTO();
    itemPedidoDTO.setId(1L);
    itemPedidoDTO.setPedidoid(1L);
    itemPedidoDTO.setQuantidade(1);
    itemPedidoDTO.setObservacao("Test Observation");
    pedidoDTO.setItemPedidoDTOs(Arrays.asList(itemPedidoDTO));

    ProdutoDTO produtoDTO = new ProdutoDTO();
    produtoDTO.setId(1L);
    produtoDTO.setNome("Test Product");
    produtoDTO.setDescricao("Test Description");
    produtoDTO.setPreco(new BigDecimal("100.00"));
    produtoDTO.setCategoriaId(1L);
    produtoDTO.setCategoriaNome("Test Category");
    produtoDTO.setImagens(Arrays.asList("image1", "image2"));
    itemPedidoDTO.setProdutoDTO(produtoDTO);

    pedidoDTO.setItemPedidoDTOs(Arrays.asList(itemPedidoDTO));

    return pedidoDTO;
  }

  private Pedido createFakePedido() {
    Pedido pedido = new Pedido();
    pedido.setId(1L);
    pedido.setNumeroPedido("123456");
    pedido.setValorPedido(new BigDecimal("100.00"));
    pedido.setStatusPagamento(StatusPagamento.APROVADO);
    pedido.setEstado(Estado.RECEBIDO);
    pedido.setDataPedido(LocalDateTime.parse("2024-05-16T08:47:35.446518200"));
    pedido.setEnviadoCozinha(false);

    Cliente cliente = new Cliente();
    cliente.setId(1L);
    cliente.setCpf("123.456.789-00");
    cliente.setNome("Test User");
    cliente.setEmail("teste@teste.com");
    pedido.setCliente(cliente);

    ItemPedido itemPedido = new ItemPedido();
    itemPedido.setId(1L);
    itemPedido.setPedidoid(1L);
    itemPedido.setQuantidade(1);
    itemPedido.setObservacao("Test Observation");
    itemPedido.setProduto(new Produto());

    Produto produto = new Produto();
    produto.setId(1L);
    produto.setNome("Test Product");
    produto.setDescricao("Test Description");
    produto.setPreco(new BigDecimal("100.00"));
    produto.setCategoria(new Categoria());
    produto.getCategoria().setId(1L);
    produto.getCategoria().setNome("Test Category");
    produto.setImagens(Arrays.asList("image1", "image2"));
    itemPedido.setProduto(produto);

    pedido.setItens(Arrays.asList(itemPedido));

    return pedido;
  }



}

