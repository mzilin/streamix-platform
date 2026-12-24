package com.mariuszilinskas.streamix.security.filter;

import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyServiceImpl;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyServiceImpl;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;

import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_IDENTITY;
import static com.mariuszilinskas.streamix.catalog.StreamixService.USERS_ACCOUNT;
import static com.mariuszilinskas.streamix.web.constant.Headers.API_KEY_HEADER;
import static com.mariuszilinskas.streamix.web.constant.Headers.SERVICE_NAME_HEADER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class HttpApiKeyFilterTest {

    private static final String SERVICE_NAME = "infra-gateway";
    private static final String VALID_KEY = "secret-api-key";

    private final SecurityProperties properties = new SecurityProperties(
            Map.of(SERVICE_NAME, VALID_KEY, "users-account", "account-key"), null
    );
    private final HttpApiKeyFilter filter = new HttpApiKeyFilter(
            new InboundApiKeyServiceImpl(properties)
    );

    @Test
    void allowsRequestWithValidServiceNameAndKey() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, SERVICE_NAME);
        request.addHeader(API_KEY_HEADER, VALID_KEY);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        // Act
        filter.doFilter(request, response, chain);

        // Assert
        verify(chain).doFilter(request, response);
    }

    @Test
    void acceptsDirectHttpCallWithMatchingOutboundAndInboundKeys() throws Exception {
        // Arrange
        var outbound = new SecurityProperties(null, Map.of("auth-identity", "account-key"));
        var client = new OutboundApiKeyServiceImpl(USERS_ACCOUNT, outbound);
        var headers = new HttpHeaders();
        client.apply(AUTH_IDENTITY, headers);

        var request = new MockHttpServletRequest();
        String first = headers.getFirst(SERVICE_NAME_HEADER);
        assert first != null;

        request.addHeader(SERVICE_NAME_HEADER, first);
        String headersFirst = headers.getFirst(API_KEY_HEADER);
        assert headersFirst != null;

        request.addHeader(API_KEY_HEADER, headersFirst);
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        // Act
        filter.doFilter(request, response, chain);

        // Assert
        verify(chain).doFilter(request, response);
    }

    @Test
    void rejectsRequestWithWrongKey() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, SERVICE_NAME);
        request.addHeader(API_KEY_HEADER, "wrong-key");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        // Act
        filter.doFilter(request, response, chain);

        // Assert
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsRequestWithBlankKey() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, SERVICE_NAME);
        request.addHeader(API_KEY_HEADER, "   ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        // Act
        filter.doFilter(request, response, chain);

        // Assert
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsRequestWithMissingApiKeyHeader() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, SERVICE_NAME);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        // Act
        filter.doFilter(request, response, chain);

        // Assert
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsRequestWithMissingServiceNameHeader() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(API_KEY_HEADER, VALID_KEY);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        // Act
        filter.doFilter(request, response, chain);

        // Assert
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsRequestWithBlankServiceName() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, "   ");
        request.addHeader(API_KEY_HEADER, VALID_KEY);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        // Act
        filter.doFilter(request, response, chain);

        // Assert
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsKnownCallerWithoutInboundMapping() throws Exception {
        // Arrange
        var request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, "auth-session");
        request.addHeader(API_KEY_HEADER, VALID_KEY);
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        // Act
        filter.doFilter(request, response, chain);

        // Assert
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsDuplicateServiceCredentials() throws Exception {
        for (String duplicate : new String[]{SERVICE_NAME_HEADER, API_KEY_HEADER}) {
            // Arrange
            var request = new MockHttpServletRequest();
            request.addHeader(SERVICE_NAME_HEADER, SERVICE_NAME);
            request.addHeader(API_KEY_HEADER, VALID_KEY);
            request.addHeader(duplicate, "untrusted");
            var response = new MockHttpServletResponse();
            var chain = mock(FilterChain.class);

            // Act
            filter.doFilter(request, response, chain);

            // Assert
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
            verifyNoInteractions(chain);
        }
    }
}
