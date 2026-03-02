package io.example.product.handler;


import io.example.common.proto.CreateProductRequest;
import io.example.common.proto.DeleteProductReply;
import io.example.common.proto.DeleteProductRequest;
import io.example.common.proto.GetProductRequest;
import io.example.common.proto.ListProductsReply;
import io.example.common.proto.ListProductsRequest;
import io.example.common.proto.ProductReply;
import io.example.common.proto.UpdateProductRequest;
import io.example.common.proto.VertxProductServiceGrpcServer.ProductServiceApi;
import io.example.product.model.Product;
import io.example.product.repository.ProductRepository;
import io.vertx.core.Future;

public class ProductGrpcService implements ProductServiceApi {
  private final ProductRepository repository;

  public ProductGrpcService(ProductRepository repository) {
    this.repository = repository;
  }

  @Override
  public Future<ProductReply> getProduct(GetProductRequest request) {
    return repository.findById(request.getId())
      .map(product -> {
        if (product == null) {
          throw new IllegalArgumentException("Product not found: " + request.getId());
        }
        return toReply(product);
      });
  }

  @Override
  public Future<ListProductsReply> listProducts(ListProductsRequest request) {
    int page = request.getPage() <= 0 ? 1 : request.getPage();
    int size = request.getSize() <= 0 ? 10 : request.getSize();

    return repository.findAll(page, size)
      .compose(products -> repository.count()
        .map(total -> {
          ListProductsReply.Builder builder = ListProductsReply.newBuilder()
            .setTotal(total)
            .setPage(page)
            .setSize(size);
          for (Product p : products) {
            builder.addProducts(toReply(p));
          }
          return builder.build();
        }));
  }

  @Override
  public Future<ProductReply> createProduct(CreateProductRequest request) {
    return repository.create(
      request.getName(),
      request.getDescription(),
      request.getPrice(),
      request.getStock()
    ).map(this::toReply);
  }

  @Override
  public Future<ProductReply> updateProduct(UpdateProductRequest request) {
    return repository.update(
      request.getId(),
      request.getName(),
      request.getDescription(),
      request.getPrice(),
      request.getStock()
    ).map(product -> {
      if (product == null) {
        throw new IllegalArgumentException("Product not found: " + request.getId());
      }
      return toReply(product);
    });
  }

  @Override
  public Future<DeleteProductReply> deleteProduct(DeleteProductRequest request) {
    return repository.delete(request.getId())
      .map(deleted -> DeleteProductReply.newBuilder()
        .setSuccess(deleted)
        .setMessage(deleted ? "Product deleted successfully" : "Product not found")
        .build());
  }

  private ProductReply toReply(Product p) {
    return ProductReply.newBuilder()
      .setId(p.getId())
      .setName(p.getName())
      .setDescription(p.getDescription() != null ? p.getDescription() : "")
      .setPrice(p.getPrice())
      .setStock(p.getStock())
      .setCreatedAt(p.getCreatedAt() != null ? p.getCreatedAt().toString() : "")
      .setUpdatedAt(p.getUpdatedAt() != null ? p.getUpdatedAt().toString() : "")
      .build();
  }
}