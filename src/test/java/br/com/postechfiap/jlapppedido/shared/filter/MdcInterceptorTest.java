package br.com.postechfiap.jlapppedido.shared.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class MdcInterceptorTest {

  private final MdcInterceptor interceptor = new MdcInterceptor();

  @Test
  void reaproveitaXReqIdValidoEDevolveNaResposta() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(MdcInterceptor.HEADER, "abc-123");
    MockHttpServletResponse response = new MockHttpServletResponse();

    interceptor.preHandle(request, response, null);

    assertEquals("abc-123", MDC.get(MdcInterceptor.HEADER));
    assertEquals("abc-123", response.getHeader(MdcInterceptor.HEADER));
    interceptor.afterCompletion(request, response, null, null);
    assertNull(MDC.get(MdcInterceptor.HEADER));
  }

  @Test
  void geraNovoQuandoAusenteOuInvalido() {
    assertEquals(32, MdcInterceptor.idDe(null).length());
    assertNotEquals("a b\nlog falso", MdcInterceptor.idDe("a b\nlog falso"));
    assertNotEquals("x".repeat(65), MdcInterceptor.idDe("x".repeat(65)));
  }
}
