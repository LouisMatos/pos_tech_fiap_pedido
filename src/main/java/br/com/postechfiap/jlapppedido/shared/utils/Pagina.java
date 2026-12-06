package br.com.postechfiap.jlapppedido.shared.utils;

import java.util.List;
import java.util.function.Function;

/** Página de uma listagem (contrato JSON de GET /pedidos e GET /produtos). */
public record Pagina<T>(List<T> itens, int pagina, int tamanho, long total) {

  public static final int TAMANHO_PADRAO = 20;
  public static final int TAMANHO_MAXIMO = 100;

  public <R> Pagina<R> map(Function<T, R> conversor) {
    return new Pagina<>(itens.stream().map(conversor).toList(), pagina, tamanho, total);
  }

  /** Página negativa vira 0; tamanho fora de 1..100 vai para o limite mais próximo. */
  public static int paginaValida(int pagina) {
    return Math.max(pagina, 0);
  }

  public static int tamanhoValido(int tamanho) {
    return Math.min(Math.max(tamanho, 1), TAMANHO_MAXIMO);
  }
}
