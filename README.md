# JWT SSO Spring Boot (JDBC / JdbcTemplate)

This project is a ready-to-read implementation of a custom JWT SSO using Java 21, Spring Boot (3.5.x) and PostgreSQL (schema `dpai`) using JdbcTemplate.

Contents:
- pom.xml (dependencies)
- SQL DDL for schema `dpai`
- Project structure
- Entities/DTOs
- JDBC repositories (JdbcTemplate)
- Services (user management, auth, refresh tokens)
- JWT utilities (create/verify)
- Spring Security config + JWT filter
- Swagger/OpenAPI UI

To run:
1. Create PostgreSQL database `dpai` and run `dpai-ddl.sql`.
2. Update `src/main/resources/application.yml` datasource credentials and JWT secret.
3. Build and run with Maven: `./mvnw spring-boot:run` or `mvn clean package && java -jar target/*.jar`

Swagger UI available at: `http://localhost:8080/swagger-ui.html` (springdoc)

