locals {
  services = toset(["eureka-server", "api-gateway", "auth-service", "course-service", "enrollment-service", "payment-service"])
  database_services = toset(["auth-service", "course-service", "enrollment-service", "payment-service"])
}
resource "docker_network" "app" {
  name = "soapro-tf-network"
}
resource "docker_volume" "db" {
  name = "soapro-tf-postgres-data"
  lifecycle {
    prevent_destroy = true
  }
}
resource "docker_image" "postgres" {
  name = "postgres:16"
  keep_locally = true
}
resource "docker_container" "postgres" {
  name = "soapro-tf-postgres"
  image = docker_image.postgres.image_id
  env = ["POSTGRES_DB=soapro", "POSTGRES_USER=postgres", "POSTGRES_PASSWORD=${var.db_password}"]
  networks_advanced {
    name = docker_network.app.name
    aliases = ["postgres"]
  }
  volumes {
    volume_name = docker_volume.db.name
    container_path = "/var/lib/postgresql/data"
  }
  upload {
    file = "/docker-entrypoint-initdb.d/01-init.sql"
    content = file("${path.module}/../docker/init.sql")
  }
  healthcheck {
    test = ["CMD-SHELL", "pg_isready -U postgres -d soapro"]
    interval = "5s"
    timeout = "5s"
    retries = 20
  }
  wait = true
  wait_timeout = 120
}
# Reuse the six images already built by Docker Compose.
resource "docker_image" "service" {
  for_each = local.services
  name = "soapro/${each.key}:local"
  keep_locally = true
}
resource "docker_container" "eureka" {
  name = "soapro-tf-eureka-server"
  image = docker_image.service["eureka-server"].image_id
  restart = "on-failure"
  env = ["EUREKA_INSTANCE_HOSTNAME=eureka-server"]
  networks_advanced {
    name = docker_network.app.name
    aliases = ["eureka-server"]
  }
  ports {
    internal = 8761
    external = 8762
    ip = "127.0.0.1"
  }
}
resource "docker_container" "gateway" {
  name = "soapro-tf-api-gateway"
  image = docker_image.service["api-gateway"].image_id
  restart = "on-failure"
  env = ["EUREKA_SERVER_URL=http://eureka-server:8761/eureka/", "JWT_SECRET=${var.jwt_secret}"]
  networks_advanced {
    name = docker_network.app.name
    aliases = ["api-gateway"]
  }
  ports {
    internal = 8080
    external = 8090
    ip = "127.0.0.1"
  }
  depends_on = [docker_container.eureka]
}
resource "docker_container" "service" {
  for_each = local.database_services
  name = "soapro-tf-${each.key}"
  image = docker_image.service[each.key].image_id
  restart = "on-failure"
  env = [
    "EUREKA_SERVER_URL=http://eureka-server:8761/eureka/",
    "JWT_SECRET=${var.jwt_secret}",
    "SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/soapro?currentSchema=${trimsuffix(each.key, "-service")}_schema",
    "SPRING_DATASOURCE_USERNAME=postgres",
    "SPRING_DATASOURCE_PASSWORD=${var.db_password}"
  ]
  networks_advanced {
    name = docker_network.app.name
    aliases = [each.key]
  }
  depends_on = [docker_container.postgres, docker_container.eureka]
}
