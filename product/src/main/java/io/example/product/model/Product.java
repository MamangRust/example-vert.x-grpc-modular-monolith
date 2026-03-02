package io.example.product.model;

import io.vertx.core.json.JsonObject;

import java.time.LocalDateTime;

public class Product {

  private String id;
  private String name;
  private String description;
  private double price;
  private int stock;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  public Product() {}

  public static Product fromRow(io.vertx.sqlclient.Row row) {
    Product p = new Product();
    p.setId(row.getUUID("id").toString());
    p.setName(row.getString("name"));
    p.setDescription(row.getString("description"));
    p.setPrice(row.getDouble("price"));
    p.setStock(row.getInteger("stock"));
    p.setCreatedAt(row.getLocalDateTime("created_at"));
    p.setUpdatedAt(row.getLocalDateTime("updated_at"));
    return p;
  }

  public JsonObject toJson() {
    return new JsonObject()
      .put("id", id)
      .put("name", name)
      .put("description", description)
      .put("price", price)
      .put("stock", stock)
      .put("created_at", createdAt != null ? createdAt.toString() : null)
      .put("updated_at", updatedAt != null ? updatedAt.toString() : null);
  }

  // Getters & Setters
  public String getId() { return id; }
  public void setId(String id) { this.id = id; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }

  public double getPrice() { return price; }
  public void setPrice(double price) { this.price = price; }

  public int getStock() { return stock; }
  public void setStock(int stock) { this.stock = stock; }

  public LocalDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

  public LocalDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
