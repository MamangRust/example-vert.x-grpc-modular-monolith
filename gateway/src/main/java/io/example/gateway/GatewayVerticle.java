package io.example.gateway;

import io.example.common.config.AppConfig;
import io.example.common.model.ApiResponse;
import io.example.common.proto.*;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.core.net.SocketAddress;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import io.vertx.grpc.client.GrpcClient;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GatewayVerticle extends AbstractVerticle {

  private static final Logger log = LoggerFactory.getLogger(GatewayVerticle.class);

  private VertxProductServiceGrpcClient productStub;

  public static void main(String[] args) {
    Vertx vertx = Vertx.vertx();

    JsonObject config = new JsonObject()
        .put("port", 8080)
        .put("product_host", "localhost")
        .put("product_grpc_port", 8081);

    DeploymentOptions options = new DeploymentOptions()
        .setConfig(config);

    vertx.deployVerticle(new GatewayVerticle(), options)
        .onSuccess(id -> {
          System.out.println("✅ Gateway Service Berhasil Deploy! ID: " + id);
          System.out.println("🌐 Gateway HTTP berjalan pada port 8080");
        })
        .onFailure(err -> {
          System.err.println("❌ Gagal menjalankan GatewayVerticle");
          err.printStackTrace();
        });
  }

  @Override
  public void start(Promise<Void> startPromise) {
    AppConfig cfg = AppConfig.from(config());

    String productHost = config().getString("product_host", "localhost");
    int productGrpcPort = config().getInteger("product_grpc_port", 9090);

    GrpcClient client = GrpcClient.client(vertx);
    this.productStub = new VertxProductServiceGrpcClient(client,
        SocketAddress.inetSocketAddress(productGrpcPort, productHost));

    Router router = Router.router(vertx);
    router.route().handler(BodyHandler.create());
    router.route().handler(ctx -> {
      ctx.response().putHeader("Content-Type", "application/json");
      ctx.next();
    });

    router.get("/api/products").handler(this::listProducts);
    router.get("/api/products/:id").handler(this::getProduct);
    router.post("/api/products").handler(this::createProduct);
    router.put("/api/products/:id").handler(this::updateProduct);
    router.delete("/api/products/:id").handler(this::deleteProduct);

    router.get("/health").handler(ctx -> ctx.response().end(new JsonObject().put("status", "UP").encode()));

    router.errorHandler(404, ctx -> ctx.response().setStatusCode(404)
        .end(ApiResponse.error(404, "Route not found").encode()));

    vertx.createHttpServer()
        .requestHandler(router)
        .listen(cfg.getPort())
        .onSuccess(s -> {
          log.info("GatewayVerticle started on port {}", cfg.getPort());
          startPromise.complete();
        })
        .onFailure(startPromise::fail);
  }

  private void listProducts(RoutingContext ctx) {
    int page = intParam(ctx, "page", 1);
    int size = intParam(ctx, "size", 10);

    ListProductsRequest req = ListProductsRequest.newBuilder()
        .setPage(page).setSize(size).build();

    productStub.listProducts(req)
        .onSuccess(reply -> {
          var arr = new io.vertx.core.json.JsonArray();
          reply.getProductsList().forEach(p -> arr.add(productToJson(p)));
          ctx.response().end(
              ApiResponse.paginated(arr, reply.getTotal(), reply.getPage(), reply.getSize()).encode());
        })
        .onFailure(e -> handleError(ctx, e));
  }

  private void getProduct(RoutingContext ctx) {
    String id = ctx.pathParam("id");
    GetProductRequest req = GetProductRequest.newBuilder().setId(id).build();

    productStub.getProduct(req)
        .onSuccess(reply -> ctx.response().end(
            ApiResponse.success(productToJson(reply)).encode()))
        .onFailure(e -> ctx.response().setStatusCode(404)
            .end(ApiResponse.error(404, "Product not found").encode()));
  }

  private void createProduct(RoutingContext ctx) {
    JsonObject body = ctx.body().asJsonObject();
    if (body == null) {
      ctx.response().setStatusCode(400).end(ApiResponse.error(400, "Request body required").encode());
      return;
    }

    CreateProductRequest req = CreateProductRequest.newBuilder()
        .setName(body.getString("name", ""))
        .setDescription(body.getString("description", ""))
        .setPrice(body.getDouble("price", 0.0))
        .setStock(body.getInteger("stock", 0))
        .build();

    productStub.createProduct(req)
        .onSuccess(reply -> ctx.response().setStatusCode(201)
            .end(ApiResponse.success(productToJson(reply)).encode()))
        .onFailure(e -> handleError(ctx, e));
  }

  private void updateProduct(RoutingContext ctx) {
    String id = ctx.pathParam("id");
    JsonObject body = ctx.body().asJsonObject();
    if (body == null) {
      ctx.response().setStatusCode(400).end(ApiResponse.error(400, "Request body required").encode());
      return;
    }

    UpdateProductRequest req = UpdateProductRequest.newBuilder()
        .setId(id)
        .setName(body.getString("name", ""))
        .setDescription(body.getString("description", ""))
        .setPrice(body.getDouble("price", 0.0))
        .setStock(body.getInteger("stock", 0))
        .build();

    productStub.updateProduct(req)
        .onSuccess(reply -> ctx.response().end(ApiResponse.success(productToJson(reply)).encode()))
        .onFailure(e -> ctx.response().setStatusCode(404)
            .end(ApiResponse.error(404, "Product not found").encode()));
  }

  private void deleteProduct(RoutingContext ctx) {
    String id = ctx.pathParam("id");
    DeleteProductRequest req = DeleteProductRequest.newBuilder().setId(id).build();

    productStub.deleteProduct(req)
        .onSuccess(reply -> ctx.response().end(
            ApiResponse.success(reply.getMessage()).encode()))
        .onFailure(e -> handleError(ctx, e));
  }

  private JsonObject productToJson(ProductReply p) {
    return new JsonObject()
        .put("id", p.getId())
        .put("name", p.getName())
        .put("description", p.getDescription())
        .put("price", p.getPrice())
        .put("stock", p.getStock())
        .put("created_at", p.getCreatedAt())
        .put("updated_at", p.getUpdatedAt());
  }

  private void handleError(RoutingContext ctx, Throwable e) {
    log.error("Request failed", e);
    ctx.response().setStatusCode(500)
        .end(ApiResponse.error(500, "Internal server error: " + e.getMessage()).encode());
  }

  private int intParam(RoutingContext ctx, String name, int def) {
    String val = ctx.queryParams().get(name);
    if (val == null)
      return def;
    try {
      return Integer.parseInt(val);
    } catch (Exception e) {
      return def;
    }
  }
}
