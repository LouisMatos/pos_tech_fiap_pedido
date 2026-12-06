package br.com.postechfiap.jlapppedido.domain.produto.gateway;

import br.com.postechfiap.jlapppedido.shared.utils.Pagina;
import java.util.List;
import java.util.Optional;
import br.com.postechfiap.jlapppedido.domain.produto.model.Produto;

public interface IProdutoGateway {

  public Produto inserir(Produto produto);

  public Produto atualizar(Produto produto);

  public void deletar(Long id);

  public Pagina<Produto> buscarProdutos(int pagina, int tamanho);

  public Optional<Produto> buscarProdutoPorId(Long id);

  public List<Produto> buscarProdutosPorCategoria(Long categoriaId);

}
