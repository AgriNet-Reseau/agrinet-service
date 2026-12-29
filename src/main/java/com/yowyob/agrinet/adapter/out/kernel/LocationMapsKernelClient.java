package com.yowyob.agrinet.adapter.out.kernel;

import org.springframework.beans.factory.annotation.Value;
import java.time.Duration;
import java.util.concurrent.TimeoutException;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import com.yowyob.agrinet.adapter.in.web.KernelApiException;

@Component
public class LocationMapsKernelClient {

  private static final Duration TIMEOUT = Duration.ofSeconds(10);
  private static final String TARGET = "Location & Maps";
  private final String basePath;
  private final WebClient kernelWebClient;

  public LocationMapsKernelClient(WebClient kernelWebClient, @Value("${LOCATION_MAPS_BASE_URL:https://map.yowyob.com}") String basePath) {
    this.kernelWebClient = kernelWebClient;
    this.basePath = basePath;
  }

  public Mono<String> get(String path) {
    return kernelWebClient.get()
        .uri(resolve(path))
        .retrieve()
        .bodyToMono(String.class)
        .transform(this::guard);
  }

  public Mono<String> post(String path, Object body) {
    return kernelWebClient.post()
        .uri(resolve(path))
        .bodyValue(body)
        .retrieve()
        .bodyToMono(String.class)
        .transform(this::guard);
  }

  /**
   * Borne l'appel dans le temps et traduit les échecs techniques en KernelApiException : un appel
   * Kernel bloqué ne doit pas immobiliser une requête entrante, et l'appelant n'a pas à connaître
   * WebClient.
   */
  private Mono<String> guard(Mono<String> call) {
    return call
        .timeout(TIMEOUT)
        .onErrorMap(WebClientResponseException.class,
            error -> new KernelApiException(error.getStatusCode().value(),
                TARGET + " a répondu " + error.getStatusCode().value(), error))
        .onErrorMap(TimeoutException.class,
            error -> new KernelApiException(504, TARGET + " n'a pas répondu dans les "
                + TIMEOUT.toSeconds() + "s", error));
  }

  /**
   * Chemin relatif au préfixe du service (`/items`), ou chemin complet du noyau tel qu'il figure
   * dans API_USAGE.md (`/api/...`).
   */
  private String resolve(String path) {
    if (basePath.isBlank()) {
      throw new KernelApiException(503, TARGET + " : adresse non configurée (LOCATION_MAPS_BASE_URL)");
    }
    if (path == null || path.isBlank() || "/".equals(path)) return basePath;
    if (path.startsWith("/api/") && !basePath.startsWith("http")) return path;
    return basePath + (path.startsWith("/") ? path : "/" + path);
  }
}
