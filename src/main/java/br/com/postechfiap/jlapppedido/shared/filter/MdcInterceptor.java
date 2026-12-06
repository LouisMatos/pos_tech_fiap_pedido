package br.com.postechfiap.jlapppedido.shared.filter;

import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.lang.Nullable;
import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Correlation id: reaproveita o X-ReqId de entrada (se válido), senão gera um; devolve na resposta.
 * O MQConfig leva o mesmo valor para o header das mensagens publicadas.
 */
public class MdcInterceptor implements HandlerInterceptor {

  static final String HEADER = "X-ReqId";

  // Só caracteres seguros: o valor vai para log e para header de mensagem.
  private static final Pattern VALIDO = Pattern.compile("[A-Za-z0-9-]{1,64}");

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
      throws Exception {
    String id = idDe(request.getHeader(HEADER));
    MDC.put(HEADER, id);
    response.setHeader(HEADER, id);
    return true;
  }

  @Override
  public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
      Object handler, @Nullable Exception ex) throws Exception {
    MDC.remove(HEADER);
  }

  static String idDe(@Nullable String recebido) {
    if (recebido != null && VALIDO.matcher(recebido).matches()) {
      return recebido;
    }
    return UUID.randomUUID().toString().replace("-", "");
  }
}
