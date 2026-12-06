package br.com.postechfiap.jlapppedido.infra.produto.gateway;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import br.com.postechfiap.jlapppedido.shared.utils.Pagina;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import br.com.postechfiap.jlapppedido.domain.produto.gateway.IProdutoGateway;
import br.com.postechfiap.jlapppedido.domain.produto.mapper.ProdutoMapper;
import br.com.postechfiap.jlapppedido.domain.produto.model.Produto;
import br.com.postechfiap.jlapppedido.infra.config.db.repository.ProdutoRepository;
import br.com.postechfiap.jlapppedido.infra.config.db.schema.ProdutoSchema;
import br.com.postechfiap.jlapppedido.shared.logger.log.Logger;

@Component
public class ProdutoGateway implements IProdutoGateway {

  @Autowired
  private ProdutoRepository produtoRepository;

  @Autowired
  private Logger log;

  @Override
  public Produto inserir(Produto produto) {
    ProdutoSchema produtoSchema = ProdutoMapper.toProdutoSchema(produto);
    log.info("Cadastrando novo produto na base de dados!");
    return ProdutoMapper.toDomain(produtoRepository.save(produtoSchema));
  }

  @Override
  public Produto atualizar(Produto produto) {
    ProdutoSchema produtoSchema = ProdutoMapper.toProdutoSchema(produto);
    log.info("Alterando produto na base de dados!");
    return ProdutoMapper.toDomain(produtoRepository.save(produtoSchema));
  }

  @Override
  public void deletar(Long id) {
    log.info("Deletando produto com ID: {} na base de dados!", id);
    produtoRepository.deleteById(id);
  }

  @Override
  public Pagina<Produto> buscarProdutos(int pagina, int tamanho) {
    log.info("Buscando produtos (página {}, tamanho {}) na base de dados!", pagina, tamanho);
    Page<ProdutoSchema> page =
        produtoRepository.findAll(PageRequest.of(pagina, tamanho, Sort.by("id")));
    return new Pagina<>(page.getContent().stream().map(ProdutoMapper::toDomain).toList(), pagina,
        tamanho, page.getTotalElements());
  }

  @Override
  public Optional<Produto> buscarProdutoPorId(Long id) {
    log.info("Buscando produto com o ID: {} na base de dados!", id);
    Optional<ProdutoSchema> produtoSchema = produtoRepository.findById(id);
    return produtoSchema.map(schema -> ProdutoMapper.toDomain(schema));
  }

  @Override
  public List<Produto> buscarProdutosPorCategoria(Long categoriaId) {
    log.info("Buscando produto com o ID: {} na base de dados!", categoriaId);
    List<ProdutoSchema> produtoSchema = produtoRepository.findByCategoriaSchemaId(categoriaId);
    return produtoSchema.stream().map(schema -> ProdutoMapper.toDomain(schema)).toList();
  }

}
