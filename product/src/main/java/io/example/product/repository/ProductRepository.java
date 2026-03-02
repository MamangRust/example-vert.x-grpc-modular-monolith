package io.example.product.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;


import io.example.product.model.Product;
import io.vertx.core.Future;
import io.vertx.sqlclient.Pool;
import io.vertx.sqlclient.Row;
import io.vertx.sqlclient.Tuple;

public class ProductRepository {
  private final Pool pool;

  public ProductRepository(Pool pool) {
    this.pool = pool;
  }

  public Future<Void> initSchema() {
    String sql = """
      CREATE TABLE IF NOT EXISTS products (
        id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
        name        VARCHAR(255) NOT NULL,
        description TEXT,
        price       NUMERIC(15, 2) NOT NULL DEFAULT 0,
        stock       INT NOT NULL DEFAULT 0,
        created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
        updated_at  TIMESTAMP NOT NULL DEFAULT NOW()
      );
      """;
    return pool.query(sql).execute().mapEmpty();
  }

  public Future<Product> findById(String id) {
    return pool.preparedQuery("SELECT * FROM products WHERE id = $1")
      .execute(Tuple.of(UUID.fromString(id)))
      .map(rows -> {
        if (rows.rowCount() == 0) return null;
        return Product.fromRow(rows.iterator().next());
      });
  }

  public Future<List<Product>> findAll(int page, int size) {
    int offset = (page - 1) * size;
    return pool.preparedQuery("SELECT * FROM products ORDER BY created_at DESC LIMIT $1 OFFSET $2")
      .execute(Tuple.of(size, offset))
      .map(rows -> {
        List<Product> list = new ArrayList<>();
        for (Row row : rows) {
          list.add(Product.fromRow(row));
        }
        return list;
      });
  }

  public Future<Integer> count() {
    return pool.query("SELECT COUNT(*) AS total FROM products")
      .execute()
      .map(rows -> rows.iterator().next().getInteger("total"));
  }

  public Future<Product> create(String name, String description, double price, int stock) {
    String sql = """
      INSERT INTO products (name, description, price, stock)
      VALUES ($1, $2, $3, $4)
      RETURNING *
      """;
    return pool.preparedQuery(sql)
      .execute(Tuple.of(name, description, price, stock))
      .map(rows -> Product.fromRow(rows.iterator().next()));
  }

  public Future<Product> update(String id, String name, String description, double price, int stock) {
    String sql = """
      UPDATE products
      SET name = $2, description = $3, price = $4, stock = $5, updated_at = NOW()
      WHERE id = $1
      RETURNING *
      """;
    return pool.preparedQuery(sql)
      .execute(Tuple.of(UUID.fromString(id), name, description, price, stock))
      .map(rows -> {
        if (rows.rowCount() == 0) return null;
        return Product.fromRow(rows.iterator().next());
      });
  }

  public Future<Boolean> delete(String id) {
    return pool.preparedQuery("DELETE FROM products WHERE id = $1")
      .execute(Tuple.of(UUID.fromString(id)))
      .map(rows -> rows.rowCount() > 0);
  }
}
