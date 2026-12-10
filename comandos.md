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

## Servicio de correo
export APP_MAIL_ENABLED=true
export APP_BASE_URL=http://localhost:8080
export MAIL_HOST=smtp.gmail.com
export MAIL_PORT=587
export MAIL_USERNAME=todolistg2@gmail.com
export MAIL_PASSWORD='wwzz zoze sefu kahr'
export MAIL_FROM=todolistg2@gmail.com
export MAIL_SMTP_AUTH=true
export MAIL_SMTP_STARTTLS=true

## Servicio de inicio de sesion externo
export GOOGLE_CLIENT_ID='623907207807-bkjgqp85e1jhtvp5koicbtjrm5aji5qq.apps.googleusercontent.com'
export GOOGLE_CLIENT_SECRET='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'
export GITHUB_CLIENT_ID='Ov23lipaXisQVm7glTJQ'
export GITHUB_CLIENT_SECRET='08639dc7fcde653edc48c7a669812141be01ca94'