# Spec: paginação das listagens e carga JPA enxuta (F4)

## Contexto
O pedido carrega muito mais do que usa. Pontos confirmados no código em 2026-12-06:
- **Histórico do cliente sem uso:** `ClienteMapper.toDomain` mapeia `pedidosSchema`, e `ClienteSchema.pedidosSchema` é EAGER. Carregar um pedido carrega todos os pedidos do mesmo cliente (com itens, produtos e categorias), e ninguém lê esse histórico (`Cliente.getPedidos()` só é usado no caminho inverso, domínio → schema).
- **Relações EAGER que ninguém lê:** `CategoriaSchema.produtoSchemas` e `ItemPedidoSchema.pedidoSchema` também são EAGER e nenhum mapper as lê.
- **`findAll()` sem paginação, filtrado em memória:**
  - `GET /pedidos` e `GET /produtos`;
  - o scheduler da cozinha, a cada 30 s;
  - o acompanhamento;
  - a busca por categoria.
- **N+1 explícito:** `buscarTodos` chama `buscarItemPedido` para cada pedido.

## Requisitos
- **LAZY no que ninguém lê:** `ClienteSchema.pedidosSchema`, `CategoriaSchema.produtoSchemas` e `ItemPedidoSchema.pedidoSchema`. `ClienteMapper.toDomain` deixa de mapear `pedidos`.
- **O resto continua EAGER:** as relações que os mappers usam fora de transação (`open-in-view=false`) são pedido → cliente, pedido → itens, item → produto e produto → categoria.
- **N+1 vira lotes:** `hibernate.default_batch_fetch_size=50` faz as relações carregarem em lotes de até 50 ids, em vez de uma consulta por linha.
- **Consultas filtradas no banco:**
  - scheduler: `findByStatusPagamentoAndEstadoAndEnviadoCozinhaFalse(APROVADO, RECEBIDO)`;
  - acompanhamento: `findByEstadoNot(FINALIZADO)`;
  - produtos por categoria: `findByCategoriaSchemaId(id)`.
- **Paginação em `GET /api/v1/pedidos` e `GET /api/v1/produtos`:**
  - parâmetros `pagina` (default 0) e `tamanho` (default 20, limitado a 1..100);
  - ordenação: pedidos do mais recente para o mais antigo (`id` decrescente); produtos por `id` crescente (catálogo).
- `buscarTodos` continua buscando os itens pedido a pedido, mas só os da página (no máximo 100).
  - Corrigido na revisão de 2026-12-07: a primeira versão desta spec removia essa busca dizendo que os itens "já vinham no mapeamento". Não vêm, porque os itens são ligados por `itens_pedido.pedidoid`, não pela coleção JPA (`mappedBy = "pedidoSchema"`, que fica nula), e `ItemPedidoMapper.toListDomain` nem adicionava os itens à lista.
  - Com a remoção, `GET /pedidos` devolvia `itens: []`. Lote único (`findAllByPedidoidIn`) fica para quando pesar.

## Não-Requisitos
- Não troca ManyToOne para LAZY nem adiciona `@Transactional` nos gateways.
- Não pagina `/produtos/{id}/categoria` nem `/pedidos/acompanhamento`. A tela de acompanhamento mostra tudo o que não está finalizado.
- Não mede antes e depois neste ambiente. A medição fica para o próximo ciclo do dev (p50 de `GET /produtos` e `GET /pedidos`).

## Contrato (breaking)
`GET /api/v1/pedidos?pagina=0&tamanho=20` e `GET /api/v1/produtos?pagina=0&tamanho=20` passam a devolver:
```json
{"itens": [ ... PedidoDTO|ProdutoDTO ... ], "pagina": 0, "tamanho": 20, "total": 57}
```
Antes devolviam um array JSON.
- `GET /produtos` sem nenhum produto: antes era 422 (`Nenhum produto cadastrado!`), agora é 200 com `itens: []`.
- `tamanho` fora de 1..100 é ajustado para o limite mais próximo.
- **Quem precisa mudar:** a coleção Postman (`Postman/`) e o smoke do `ambiente-local/ambiente-local.sh`. O `deploy-services-dev.sh` só checa o status 200.

## Critérios de Aceite
- Dados 25 produtos, quando `GET /produtos?pagina=1&tamanho=10`, então vêm 10 itens, `pagina` 1, `tamanho` 10 e `total` 25.
- Dado `tamanho=500`, então `tamanho` 100.
- Dado um cliente com 3 pedidos, quando um desses pedidos é carregado, então os outros 2 não são carregados (não existe mais o mapeamento cliente → pedidos).
- Dado o scheduler, quando roda, então só pedidos `APROVADO`/`RECEBIDO`/não enviados saem do banco.

## Constitution check
- [x] Respeita o layering: a paginação entra pelo controller, o use case orquestra e o gateway e o repository consultam.
- [x] Não cruza serviços: nenhum evento muda.
- [x] Muda contrato existente e está marcado como **breaking** (HTTP de `GET /pedidos` e `GET /produtos`).
