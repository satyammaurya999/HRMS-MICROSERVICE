package com.example.hrmsapigateway.config;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class AcceptEncodingFilterTest {

    private final AcceptEncodingFilter filter = new AcceptEncodingFilter();

    @Test
    void replacesUnsupportedAcceptEncodingHeadersCaseInsensitively() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Accept-Encoding", "br, zstd");
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        HttpServletRequest forwardedRequest = assertInstanceOf(HttpServletRequest.class, chain.getRequest());
        assertEquals("gzip, deflate", forwardedRequest.getHeader("accept-encoding"));
        assertEquals(Collections.singletonList("gzip, deflate"),
                Collections.list(forwardedRequest.getHeaders("ACCEPT-ENCODING")));
    }
}
