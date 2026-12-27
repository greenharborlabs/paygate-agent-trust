package com.greenharborlabs.paygate.reference.http;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.greenharborlabs.paygate.reference.api.ApiProblem;
import com.greenharborlabs.paygate.reference.config.PaygateReferenceProperties;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;

/** Exercises the real HTTP client against a loopback server. */
class SafeHttpClientFetchTest {
  private static final String DOMAIN = "target.test";
  private static final int MAX_BODY_BYTES = 1024;
  private static final Duration DEADLINE = Duration.ofSeconds(10);

  private final SafeHttpClient client =
      new SafeHttpClient(
          new PaygateReferenceProperties(
              1, 2, 3, 6, MAX_BODY_BYTES, 8192, 32, 15, 16, "unused", "unused", "test-key"));
  private final AtomicInteger requests = new AtomicInteger();
  private ServerSocket server;

  @BeforeEach
  void openServer() throws IOException {
    server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
  }

  @AfterEach
  void closeServer() throws IOException {
    server.close();
  }

  @ParameterizedTest
  @ValueSource(ints = {429, 503})
  void returnsRetryableStatusAfterOneRequestDespiteRetryAfter(int status) {
    serve(
        out ->
            out.write(
                ("HTTP/1.1 " + status + " Busy\r\nRetry-After: 60\r\nContent-Length: 0\r\n\r\n")
                    .getBytes(US_ASCII)));

    var response = assertTimeoutPreemptively(DEADLINE, this::fetch);

    assertThat(response.statusCode()).isEqualTo(status);
    assertThat(requests).hasValue(1);
  }

  @Test
  void doesNotRetryWhenTargetDropsConnection() {
    serve(out -> {});

    assertThatThrownBy(() -> assertTimeoutPreemptively(DEADLINE, this::fetch))
        .isInstanceOfSatisfying(
            ApiProblem.class, problem -> assertThat(problem.code()).isEqualTo("TARGET_FETCH_FAILED"));
    assertThat(requests).hasValue(1);
  }

  @Test
  void stopsReadingAndDisconnectsOnceBodyCapIsReached() throws Exception {
    CountDownLatch disconnected = new CountDownLatch(1);
    serve(
        out -> {
          out.write("HTTP/1.1 200 OK\r\nContent-Length: 1000000000\r\n\r\n".getBytes(US_ASCII));
          out.write("a".repeat(MAX_BODY_BYTES + 1).getBytes(US_ASCII));
          try {
            // Trickle inside the read timeout until the client hangs up.
            while (true) {
              out.write('a');
              Thread.sleep(20);
            }
          } catch (IOException ex) {
            disconnected.countDown();
          }
        });

    var response = assertTimeoutPreemptively(DEADLINE, this::fetch);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).hasSize(MAX_BODY_BYTES);
    assertThat(disconnected.await(5, TimeUnit.SECONDS)).isTrue();
  }

  @Test
  void returnsCompleteBodyBelowCap() {
    serve(
        out ->
            out.write("HTTP/1.1 200 OK\r\nContent-Length: 5\r\n\r\nhello".getBytes(US_ASCII)));

    var response = assertTimeoutPreemptively(DEADLINE, this::fetch);

    assertThat(response.body()).isEqualTo("hello");
  }

  private SafeHttpClient.SafeHttpResponse fetch() {
    return client.fetch(
        DOMAIN,
        List.of(server.getInetAddress()),
        HttpMethod.GET,
        URI.create("http://" + DOMAIN + ":" + server.getLocalPort() + "/"));
  }

  /** Answers each connection's first request with {@code handler}, then closes the connection. */
  private void serve(Handler handler) {
    Thread.ofVirtual()
        .start(
            () -> {
              while (!server.isClosed()) {
                try {
                  Socket socket = server.accept();
                  Thread.ofVirtual().start(() -> respond(socket, handler));
                } catch (IOException ex) {
                  return;
                }
              }
            });
  }

  private void respond(Socket socket, Handler handler) {
    try (socket) {
      var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), US_ASCII));
      String line = in.readLine();
      if (line == null) return;
      requests.incrementAndGet();
      while (line != null && !line.isEmpty()) line = in.readLine();
      handler.respond(socket.getOutputStream());
    } catch (IOException ex) {
      // The client hung up; assertions cover the outcome.
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
    }
  }

  @FunctionalInterface
  private interface Handler {
    void respond(OutputStream out) throws IOException, InterruptedException;
  }
}
