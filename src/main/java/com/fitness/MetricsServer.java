package com.fitness;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class MetricsServer {
    private final HttpServer server;

    public MetricsServer(PrometheusMeterRegistry registry, int port) throws Exception {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/metrics", exchange -> {
            String response = registry.scrape(); // текст в формате Prometheus
            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/plain; version=0.0.4");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        System.out.println("Metrics server started on port " + server.getAddress().getPort());
    }

    public int getPort() { return server.getAddress().getPort(); }

    public void stop() {
        server.stop(0);
    }
}
