package io.example.common.config;

import io.vertx.core.json.JsonObject;

public class AppConfig {

  private final JsonObject config;

  public AppConfig(JsonObject config) {
    this.config = config;
  }

  public String getHost() {
    return config.getString("host", "0.0.0.0");
  }

  public int getPort() {
    return config.getInteger("port", 8080);
  }

  public int getGrpcPort() {
    return config.getInteger("grpc_port", 9090);
  }

  public JsonObject getDatabaseConfig() {
    return config.getJsonObject("database", new JsonObject()
      .put("host", "localhost")
      .put("port", 5432)
      .put("database", "vertxdb")
      .put("user", "vertx")
      .put("password", "vertx")
      .put("pool_size", 5));
  }

  public static AppConfig from(JsonObject config) {
    return new AppConfig(config);
  }
}
