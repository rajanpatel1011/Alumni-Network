# Alumni Network

Alumni Network has been migrated from a Java Servlet/JSP application to Spring Boot 4 and Thymeleaf. All public, member/community, moderator, and administrator workflows run on Spring MVC and Thymeleaf; legacy servlet classes, JSP files, `web.xml`, and `WEB-INF` have been retired from the repository.

## Requirements

- Java 17 or newer
- Maven 3.6 or newer
- MySQL compatible with the existing schema

## Run locally

The existing JDBC layer reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables, or the local `config/database.properties` file. To start a disposable local MariaDB and restore the included legacy data plus the Phase 1 verification schema, run:

```sh
docker compose up -d database
export DB_URL=jdbc:mysql://localhost:3307/aumninw
export DB_USERNAME=alumni_local
export DB_PASSWORD=alumni-local-only
```

The compose service mounts `src/database/aumninw.sql` and then applies the local email-verification and event-visibility compatibility patches on first initialization. Its development credentials are local-only; override them with `MYSQL_ROOT_PASSWORD`, `DB_USERNAME`, and `DB_PASSWORD` when needed. To discard and restore this disposable database, run `docker compose down -v` followed by `docker compose up -d database`.

For an already installed local MySQL or MariaDB, restore and patch a fresh local schema manually:

```sh
mysql -u root -p < src/database/aumninw.sql
mysql -u root -p aumninw < database/migrations/001-phase1-email-verification.sql
mysql -u root -p aumninw < database/migrations/002-phase3-event-visibility.sql
mysql -u root -p -e "CREATE USER IF NOT EXISTS 'alumni_local'@'localhost' IDENTIFIED BY 'choose-a-local-password'; GRANT ALL PRIVILEGES ON aumninw.* TO 'alumni_local'@'localhost';"
export DB_URL=jdbc:mysql://127.0.0.1:3306/aumninw
export DB_USERNAME=alumni_local
export DB_PASSWORD=choose-a-local-password
```

Replace the example password with a local-only value. If the `alumni_local` account already exists, update its password with `ALTER USER` as needed. Do not run the dump against a database whose existing data must be retained.

Registration verification and administrator support replies send mail through Spring Boot's `JavaMailSender`. Configure `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, and `EMAIL_FROM` in the environment. The sender defaults to `SPRING_MAIL_USERNAME`; email delivery fails explicitly when the sender address or mail service is unavailable. These settings are needed only to exercise actual email delivery.

Profile photos are stored outside the executable JAR. Set `PROFILE_UPLOAD_DIR` to a persistent writable directory in deployments; it defaults to `uploads/profile` relative to the application working directory. Uploaded photos must be valid JPEG or PNG images and are limited to 5 MB.

Gallery images and event posters use persistent on-disk storage. Set `GALLERY_UPLOAD_DIR` and `EVENT_UPLOAD_DIR` to writable directories; they default to `uploads/gallery` and `uploads/events` relative to the application working directory. Both image types must be valid JPEG or PNG and are limited to 5 MB.

Run the application with:

```sh
mvn spring-boot:run
```

The packaged application can be built with `mvn package` and started with `java -jar target/Alumni-Network-1.0.3.jar`. The server port defaults to 8080 and can be overridden with `SERVER_PORT`.

## Migration status

The migration from Servlet/JSP to Spring Boot 4 and Thymeleaf is complete. All member, moderator, and admin workflows are served by Spring MVC controllers and Thymeleaf templates. Legacy servlet classes, JSP files, `WEB-INF`, `web.xml`, and `META-INF` have been removed from the repository. Business objects and JDBC DAOs remain unchanged from the original application. The current Thymeleaf views are under `src/main/resources/templates`; static assets continue to be packaged from `WebContent`.

The restore migrations add the email verification fields expected by registration and the event visibility flag expected by event administration, both missing from the historical SQL dump. These are local compatibility patches; apply the equivalent event visibility schema migration in production before enabling the event visibility controls there.
