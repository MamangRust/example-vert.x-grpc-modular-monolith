package io.example.product;

import io.example.common.config.AppConfig;
import io.example.common.proto.VertxProductServiceGrpcServer.ProductServiceApi;
import io.example.product.handler.ProductGrpcService;
import io.example.product.repository.ProductRepository;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import io.vertx.grpc.server.GrpcServer;
import io.vertx.pgclient.PgConnectOptions;
import io.vertx.sqlclient.Pool;
import io.vertx.sqlclient.PoolOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProductVerticle extends AbstractVerticle {

  private static final Logger log = LoggerFactory.getLogger(ProductVerticle.class);

  public static void main(String[] args) {
    Vertx vertx = Vertx.vertx();

    JsonObject config = new JsonObject()
        .put("database", new JsonObject()
            .put("host", "localhost")
            .put("port", 5432)
            .put("database", "vertxdb")
            .put("user", "vertx")
            .put("password", "vertx")
            .put("pool_size", 5))
        .put("grpcPort", 8081);

    DeploymentOptions options = new DeploymentOptions()
        .setConfig(config);

    vertx.deployVerticle(new ProductVerticle(), options)
        .onSuccess(id -> {
          System.out.println("✅ Product Service Berhasil Deploy! ID: " + id);
          System.out.println("🚀 gRPC Server berjalan pada port 8081");
        })
        .onFailure(err -> {
          System.err.println("❌ Gagal menjalankan ProductVerticle");
          err.printStackTrace();
        });
  }

  @Override
  public void start(Promise<Void> startPromise) {
    AppConfig cfg = AppConfig.from(config());
    var dbCfg = cfg.getDatabaseConfig();

    PgConnectOptions connectOptions = new PgConnectOptions()
        .setHost(dbCfg.getString("host", "localhost"))
        .setPort(dbCfg.getInteger("port", 5432))
        .setDatabase(dbCfg.getString("database", "vertxdb"))
        .setUser(dbCfg.getString("user", "vertx"))
        .setPassword(dbCfg.getString("password", "vertx"));

    PoolOptions poolOptions = new PoolOptions()
        .setMaxSize(dbCfg.getInteger("pool_size", 5));

    Pool pool = Pool.pool(vertx, connectOptions, poolOptions);
    ProductRepository repository = new ProductRepository(pool);

    ProductGrpcService service = new ProductGrpcService(repository);

    repository.initSchema()
        .compose(v -> startGrpcServer(service, cfg.getGrpcPort()))
        .onSuccess(v -> {
          log.info("ProductVerticle started. gRPC on port {}", cfg.getGrpcPort());
          startPromise.complete();
        })
        .onFailure(startPromise::fail);
  }

  private Future<Void> startGrpcServer(ProductServiceApi service, int grpcPort) {
    GrpcServer grpcServer = GrpcServer.server(vertx);

    service.bindAll(grpcServer);

    return vertx.createHttpServer()
        .requestHandler(grpcServer)
        .listen(grpcPort)
        .mapEmpty();
  }
}