package com.example.oauthclient.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.web.client.RestTemplate;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.security.cert.X509Certificate;

/**
 * Relax SSL verification for OAuth2 token (and userinfo) requests so self-signed or
 * internal IDP certificates are accepted. Enable with app.oauth2.relax-ssl=true (default).
 * Do not use in production with untrusted networks.
 */
@Configuration
@ConditionalOnProperty(name = "app.oauth2.relax-ssl", havingValue = "true")
public class OAuth2SslConfig {

    private static final Logger log = LoggerFactory.getLogger(OAuth2SslConfig.class);

    @Bean
    public RestTemplate oauth2RestTemplate() throws Exception {
        log.info("OAuth2 SSL relaxation enabled: token/userinfo requests will accept any certificate");
        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, new TrustManager[]{trustAllManager()}, null);

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory() {
            @Override
            protected HttpURLConnection openConnection(URL url, Proxy proxy) throws java.io.IOException {
                HttpURLConnection connection = proxy != null
                    ? (HttpURLConnection) url.openConnection(proxy)
                    : (HttpURLConnection) url.openConnection();
                if (connection instanceof HttpsURLConnection https) {
                    https.setSSLSocketFactory(sslContext.getSocketFactory());
                    https.setHostnameVerifier((hostname, session) -> true);
                }
                return connection;
            }

            @Override
            protected void prepareConnection(HttpURLConnection connection, String httpMethod) throws java.io.IOException {
                if (connection instanceof HttpsURLConnection https) {
                    https.setSSLSocketFactory(sslContext.getSocketFactory());
                    https.setHostnameVerifier((hostname, session) -> true);
                }
                super.prepareConnection(connection, httpMethod);
            }
        };

        RestTemplate restTemplate = new RestTemplate(new BufferingClientHttpRequestFactory(factory));
        // OAuth2AccessTokenResponseHttpMessageConverter MUST come before Jackson's converter —
        // both handle application/json, but Jackson can't deserialize OAuth2AccessTokenResponse
        // (builder pattern, not a POJO). Inserting at index 0 gives it first priority for token
        // responses while keeping all defaults (StringHttpMessageConverter for JWKS, etc.).
        restTemplate.getMessageConverters().add(0, new OAuth2AccessTokenResponseHttpMessageConverter());
        restTemplate.setErrorHandler(new OAuth2ErrorResponseErrorHandler());
        restTemplate.setInterceptors(Collections.singletonList(new TokenResponseLoggingInterceptor()));
        return restTemplate;
    }

    /**
     * Logs the raw token endpoint response so we can see what the IDP returns (e.g. error JSON vs non-standard success).
     */
    private static class TokenResponseLoggingInterceptor implements ClientHttpRequestInterceptor {
        private static final Logger log = LoggerFactory.getLogger(TokenResponseLoggingInterceptor.class);

        @Override
        public ClientHttpResponse intercept(org.springframework.http.HttpRequest request, byte[] body,
                                           ClientHttpRequestExecution execution) throws IOException {
            ClientHttpResponse response = execution.execute(request, body);
            String uri = request.getURI().toString();
            if (uri.contains("/oauth/token") || uri.contains("rest/oauth/token")) {
                byte[] buf = response.getBody().readAllBytes();
                log.warn("Token endpoint response (HTTP {}): {}", response.getStatusCode(), new String(buf, StandardCharsets.UTF_8));
                return new BufferedBodyResponse(response, buf);
            }
            return response;
        }
    }

    /** Wraps a response and serves getBody() from a byte array so the stream can be read again by the token client. */
    private static class BufferedBodyResponse implements ClientHttpResponse {
        private final ClientHttpResponse delegate;
        private final byte[] body;

        BufferedBodyResponse(ClientHttpResponse delegate, byte[] body) {
            this.delegate = delegate;
            this.body = body;
        }

        @Override
        public HttpStatusCode getStatusCode() throws IOException { return delegate.getStatusCode(); }

        @Override
        public String getStatusText() throws IOException { return delegate.getStatusText(); }

        @Override
        public void close() { delegate.close(); }

        @Override
        public InputStream getBody() { return new ByteArrayInputStream(body); }

        @Override
        public org.springframework.http.HttpHeaders getHeaders() { return delegate.getHeaders(); }
    }

    private static TrustManager trustAllManager() {
        return new X509TrustManager() {
            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) {
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) {
            }

            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        };
    }
}
