# Vert.x 4.5.24 Modular Monolith

Arsitektur modular monolith menggunakan Vert.x 4.5.24 dengan komunikasi antar modul via **gRPC**, dan database **PostgreSQL 17** via Vert.x Reactive SQL Client.

```
vertx-modular/
├── common/                  ← Shared: proto stubs, config, model
│   └── src/main/proto/
│       └── product.proto    ← gRPC service definition
├── product/                 ← Product module (gRPC server :9090)
│   ├── Dockerfile
│   └── src/main/java/io/example/product/
│       ├── ProductVerticle.java
│       ├── handler/ProductGrpcService.java
│       ├── repository/ProductRepository.java
│       └── model/Product.java
├── gateway/                 ← HTTP REST gateway (:8080) → calls product via gRPC
│   ├── Dockerfile
│   └── src/main/java/io/example/gateway/
│       └── GatewayVerticle.java
├── scripts/
│   └── init.sql
├── docker-compose.yml
└── pom.xml
```

## Stack

| Komponen | Teknologi |
|---|---|
| Framework | Vert.x 4.5.24 |
| Transport antar modul | gRPC (Vert.x gRPC Server/Client) |
| REST API | Vert.x Web |
| Database | PostgreSQL 17 via `vertx-pg-client` |
| Build | Maven (multi-module) |
| Container | Docker + Docker Compose |

## Cara Jalankan

### Dengan Docker Compose (recommended)

```bash
docker-compose up --build
```

Services yang jalan:
- `postgres`  → localhost:5432
- `product`   → localhost:9090 (gRPC)
- `gateway`   → localhost:8080 (HTTP REST)

### Local Development (tanpa Docker)

1. Jalankan Postgres lokal atau via Docker saja:
   ```bash
   docker-compose up postgres
   ```

2. Build semua modul:
   ```bash
   mvn clean package -DskipTests
   ```

3. Jalankan product module:
   ```bash
   java -jar product/target/product-1.0.0-SNAPSHOT-fat.jar \
     -conf product/src/main/resources/config.json
   ```

4. Jalankan gateway:
   ```bash
   java -jar gateway/target/gateway-1.0.0-SNAPSHOT-fat.jar \
     -conf gateway/src/main/resources/config.json
   ```

## REST API Endpoints

Base URL: `http://localhost:8080`

| Method | Path | Deskripsi |
|---|---|---|
| GET | `/health` | Health check |
| GET | `/api/products?page=1&size=10` | List produk (paginated) |
| GET | `/api/products/:id` | Get produk by ID |
| POST | `/api/products` | Buat produk baru |
| PUT | `/api/products/:id` | Update produk |
| DELETE | `/api/products/:id` | Hapus produk |

### Contoh Request

```bash
# Buat produk
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Laptop","description":"Gaming laptop","price":15000000,"stock":10}'

# List produk
curl http://localhost:8080/api/products?page=1&size=5

# Get by ID
curl http://localhost:8080/api/products/<uuid>

# Update
curl -X PUT http://localhost:8080/api/products/<uuid> \
  -H "Content-Type: application/json" \
  -d '{"name":"Laptop Pro","description":"Updated","price":17000000,"stock":5}'

# Delete
curl -X DELETE http://localhost:8080/api/products/<uuid>
```

## Generate Proto Stubs

Proto source ada di `common/src/main/proto/product.proto`. Stubs di-generate otomatis saat `mvn package` menggunakan `protoc-jar-maven-plugin`. Output ke `common/src/main/java/io/example/common/proto/`.

Modul `gateway` dan `product` keduanya depend ke `common`, sehingga keduanya bisa menggunakan generated stubs yang sama.