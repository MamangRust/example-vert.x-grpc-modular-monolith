package io.example.common.model;

import io.vertx.core.json.JsonObject;

public class ApiResponse {

  public static JsonObject success(Object data) {
    return new JsonObject()
      .put("success", true)
      .put("data", data);
  }

  public static JsonObject success(String message) {
    return new JsonObject()
      .put("success", true)
      .put("message", message);
  }

  public static JsonObject error(int code, String message) {
    return new JsonObject()
      .put("success", false)
      .put("error", new JsonObject()
        .put("code", code)
        .put("message", message));
  }

  public static JsonObject paginated(Object data, int total, int page, int size) {
    return new JsonObject()
      .put("success", true)
      .put("data", data)
      .put("pagination", new JsonObject()
        .put("total", total)
        .put("page", page)
        .put("size", size)
        .put("pages", (int) Math.ceil((double) total / size)));
  }
}
