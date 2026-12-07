# Network de Docker

docker network create network-equipo02

docker network disconnect network-equipo02 db-equipo02
docker network connect --alias postgres network-equipo02 db-equipo02

# Despliegue

## Contenedor principal

docker run -d \
 --name mads-todolist \
 --network network-equipo02 \
 --restart unless-stopped \
 -p 8080:8080 israelizqdo9/mads-todolist-equipo02:1.3.0 \
 --spring.profiles.active=postgres-prod \
 --POSTGRES_HOST=postgres

## Contenedor postgres

Para despliegue:

docker run -d --name db-equipo02 \
 --network network-equipo02 \
 --network-alias postgres \
 -v "$PWD":/mi-host \
 -e POSTGRES_USER=mads \
 -e POSTGRES_PASSWORD=mads \
 -e POSTGRES_DB=mads \
 postgres:13

## Para interactuar con la base de datos dentro del contenedor

docker exec -i db-equipo02 psql -U mads -d mads < sql/[archivo].sql

# Tests

Para ejecutar tests con perfil postgres:

Primero lanzar contendor postgres-test:

docker run -d --name postgres-test -p 5433:5432 \
 -e POSTGRES_USER=mads -e POSTGRES_PASSWORD=mads \
 -e POSTGRES_DB=mads_test postgres:13

./mvnw test -Dspring.profiles.active=postgres -DPOSTGRES_HOST=localhost -DPOSTGRES_PORT=5433

# Extras

## Listar contenedores

docker ps
