package br.com.postechfiap.jlapppedido.usecase.produto;

import br.com.postechfiap.jlapppedido.shared.utils.Pagina;
import java.util.List;
import org.springframework.stereotype.Service;
import br.com.postechfiap.jlapppedido.domain.categoria.gateway.ICategoriaGateway;
import br.com.postechfiap.jlapppedido.domain.categoria.model.Categoria;
import br.com.postechfiap.jlapppedido.domain.produto.dto.ProdutoDTO;
import br.com.postechfiap.jlapppedido.domain.produto.gateway.IProdutoGateway;
import br.com.postechfiap.jlapppedido.domain.produto.mapper.ProdutoMapper;
import br.com.postechfiap.jlapppedido.domain.produto.model.Produto;
import br.com.postechfiap.jlapppedido.shared.exception.NotFoundException;
import br.com.postechfiap.jlapppedido.shared.exception.UnprocessableEntityException;
import br.com.postechfiap.jlapppedido.shared.logger.log.Logger;

@Service
public class ProdutoUseCase {

  private final IProdutoGateway produtoGateway;

  private final ICategoriaGateway categoriaGateway;

  private final Logger log;

  public ProdutoUseCase(IProdutoGateway produtoGateway, ICategoriaGateway categoriaGateway,
      Logger log) {
    this.produtoGateway = produtoGateway;
    this.categoriaGateway = categoriaGateway;
    this.log = log;
  }

  public ProdutoDTO inserir(ProdutoDTO produtoDTO) {

    log.info("Convertendo para o dominio de Produto!");
    Produto produto = ProdutoMapper.toDomain(produtoDTO);

    log.info("Convertendo para o dominio de Categoria!");
    Categoria categoria = categoriaGateway.buscarCategoriaPorId(produto.getCategoria().getId())
        .orElseThrow(() -> new NotFoundException(
            "Categoria com ID: " + produto.getCategoria().getId() + " não encontrado!"));

    log.info("Atribuindo {} ao novo produto!", categoria.toString());
    produto.setCategoria(categoria);

    ProdutoDTO dto = ProdutoMapper.toDTO(produtoGateway.inserir(produto));
    log.info("{} salvo com sucesso!", dto.toString());
    return dto;
  }

  public ProdutoDTO atualizar(ProdutoDTO produtoDTO, Long id) {
    this.buscarProdutoPorId(id);

    log.info("Convertendo para o dominio de Produto!");
    Produto produto = ProdutoMapper.toDomain(produtoDTO);

    log.info("Convertendo para o dominio de Categoria!");
    Categoria categoria = categoriaGateway.buscarCategoriaPorId(produto.getCategoria().getId())
        .orElseThrow(() -> new NotFoundException(
            "Categoria com ID: " + produto.getCategoria().getId() + " não encontrado!"));

    log.info("Atribuindo {} ao novo produto!", categoria.toString());
    produto.setCategoria(categoria);

    log.info("Atribuindo o ID: {} do produto que será alterado!", id);
    produto.setId(id);

    ProdutoDTO dto = ProdutoMapper.toDTO(produtoGateway.atualizar(produto));
    log.info("{} alterado com sucesso!", dto.toString());

    return dto;

  }

  public void deletar(Long id) {
    this.buscarProdutoPorId(id);
    produtoGateway.deletar(id);
    log.info("Produto com ID: {} deletado com sucesso!", id);
  }

  // Página vazia é 200 com itens [] (antes era 422 sem nenhum produto).
  public Pagina<ProdutoDTO> buscarTodosProdutos(int pagina, int tamanho) {
    Pagina<ProdutoDTO> resultado = produtoGateway
        .buscarProdutos(Pagina.paginaValida(pagina), Pagina.tamanhoValido(tamanho))
        .map(ProdutoMapper::toDTO);
    log.info("Produtos encontrados: {} de {}", resultado.itens().size(), resultado.total());
    return resultado;
  }

  public ProdutoDTO buscarProdutoPorId(Long id) {
    ProdutoDTO dto = ProdutoMapper.toDTO(produtoGateway.buscarProdutoPorId(id)
        .orElseThrow(() -> new NotFoundException("Produto com ID: " + id + " não encontrado!")));
    log.info("Produto com ID: {} encontrado!", id);
    return dto;
  }

  public List<ProdutoDTO> buscarProdutosPorCategoria(Long categoriaId) {

    log.info("Recuperando produtos com a categoria ID: {}", categoriaId);
    List<Produto> produtos = produtoGateway.buscarProdutosPorCategoria(categoriaId);

    if (produtos.isEmpty()) {
      throw new UnprocessableEntityException("Nenhum produto cadastrado com essa categoria!");
    }

    log.info("Produtos com a categoria ID: {} encontrados {} !", categoriaId, produtos);
    return produtos.stream().map(produto -> ProdutoMapper.toDTO(produto)).toList();
  }

}
