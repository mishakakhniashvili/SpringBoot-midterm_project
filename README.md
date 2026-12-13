# Car Shop

A Spring Boot backend for managing cars, manufacturers, features, dealerships, and car photos. It follows the supplied Library Catalog reference's Maven, Java 17, H2, and package structure, with a new car shop implementation.

## Assignment versions

- [Midterm revision](https://github.com/mishakakhniashvili/SpringBoot-midterm_project/tree/62b229a5101ba0bf04c92530b85caa80c6f7ed28) uses an HTML multipart form and `MultipartFile`. It stores photo files locally and saves their filenames in the database. It includes validated CRUD, filtering, and pagination.
- [REST assignment revision](https://github.com/mishakakhniashvili/SpringBoot-midterm_project/tree/452981e388d614b855395e4c4d8402914cd42b4a) adds database-backed HTTP Basic with BCrypt, structured JSON errors, and Swagger authorization. Photo transport uses JSON with Base64-encoded data. This revision includes the photo storage error fix.

## Run

Install JDK 17 or newer. The Maven wrapper downloads Maven on its first run. On a fresh database, create an editor before testing protected operations. From the project directory, run the command for your shell and choose a nonblank password of at most 72 UTF-8 bytes.

**Windows PowerShell**

```powershell
try {
    $bootstrapPassword = Read-Host 'Choose an editor password' -AsSecureString
    $env:APP_BOOTSTRAP_USERNAME = 'editor'
    $env:APP_BOOTSTRAP_PASSWORD = [System.Net.NetworkCredential]::new('', $bootstrapPassword).Password
    .\mvnw.cmd spring-boot:run
} finally {
    Remove-Item Env:APP_BOOTSTRAP_PASSWORD, Env:APP_BOOTSTRAP_USERNAME -ErrorAction SilentlyContinue
}
```

**Bash on macOS or Linux**

```bash
(
    IFS= read -rsp 'Choose an editor password: ' APP_BOOTSTRAP_PASSWORD || exit 1
    printf '\n'
    export APP_BOOTSTRAP_USERNAME=editor APP_BOOTSTRAP_PASSWORD
    sh mvnw spring-boot:run
)
```

Open [the browser demo](http://localhost:8080/) and sign in to edit. Create a manufacturer, a feature, and a dealership, then add a car. Browse and filter the catalog without signing in.

Open [Swagger UI](http://localhost:8080/swagger-ui.html) and select **Authorize** to test writes or `GET /api/profile` using the same username and password. The [OpenAPI JSON](http://localhost:8080/v3/api-docs) is public.

In IntelliJ IDEA, open `pom.xml` as a Maven project, select JDK 17 or newer, and run `CarShopApplication`. Set `APP_BOOTSTRAP_USERNAME` and `APP_BOOTSTRAP_PASSWORD` in the run configuration for initial account creation.

The application creates a persistent H2 database in `data/` and saves images in `uploads/`. Both folders are excluded from Git. Run from the project root so the same paths are used. Stop the app before starting another instance against the same database.

The app stores the editor's BCrypt password hash in H2. Once the editor exists, future runs can start without the bootstrap variables. For an existing username, startup keeps the stored password. An empty database started without a bootstrap password supports public reads until an editor is provisioned. The web-based H2 console is disabled.

HTTP Basic credentials accompany each protected request. The browser demo keeps credentials in memory until you sign out or reload. Use HTTPS when accessing the API beyond localhost.

## Build and test

```powershell
.\mvnw.cmd clean verify
java -jar target/car-shop-0.0.1-SNAPSHOT.jar
```

On macOS/Linux use `sh mvnw clean verify`. Tests use in-memory H2 databases and temporary image storage. They cover CRUD, relationships, filtering, photo storage and rollback, authentication, JSON errors, and generated Swagger documentation.

## Project structure

```text
.mvn/wrapper/                 Maven wrapper configuration
pom.xml                      Dependencies and Java version
src/main/java/com/example/carshop/
    CarShopApplication.java
    controller/              REST endpoints and pagination checks
    service/                 Business rules, transactions, mapping, photo storage
    repository/              Spring Data JPA repositories and queries
    entity/                  Car, Manufacturer, Feature, Dealership, ShopUser
    dto/                     Validated request objects and response objects
    config/                  Storage, security, account provisioning, and OpenAPI configuration
    exception/               HTTP error handling
src/main/resources/
    application.properties
    static/index.html        Browser demo
src/test/java/com/example/carshop/
    controller/CarShopApiTests.java
```

Spring components use role annotations and constructor injection. Controllers and services use Lombok `@RequiredArgsConstructor` for final dependencies. Entities and the mutable car request use `@Getter`, `@Setter`, and `@NoArgsConstructor`; records already provide their own accessors. Entity relationships are excluded from generated equality, hashing, and string methods by using only these focused annotations. Database-generated normalized-name fields do not expose accessors. Entities use `@Entity`; DTOs and ordinary helper classes are not Spring beans.

Lombok is a compile-time dependency managed by Spring Boot. Maven explicitly configures its annotation processor and excludes it from the executable JAR. After pulling this change in IntelliJ, reload the Maven project. Enable annotation processing under **Settings → Build, Execution, Deployment → Compiler → Annotation Processors**. Custom constructors that normalize paths or create the upload directory remain explicit.

## Data model

- A **Manufacturer** has many cars; each car has one manufacturer (`@OneToMany` / `@ManyToOne`).
- A **Dealership** has many cars; each car has one dealership (`@OneToMany` / `@ManyToOne`).
- A **Car** has one or more features; each **Feature** can belong to many cars (`@ManyToMany`, `car_features` join table).
- Cars have a unique 17-character VIN, model, model year, positive price, optional description, and optional stored photo filename.
- Manufacturer, feature, and dealership names must be unique ignoring case. H2 generates a separate `normalized_name` column using `lower(trim(name))` with a database unique constraint, while `name` retains its display casing. This protects concurrent inserts and updates, including direct SQL writes. Dealerships require a valid email.

Deleting an assigned manufacturer, feature, or dealership returns 409. Delete or reassign its cars first. Deleting a car removes its join-table entries and photo while preserving catalog records. New image files are removed on database rollback; old photos are removed after a successful replacement or car deletion. Dedicated tests force a database constraint failure after valid images have been written and verify both creation and replacement rollback.

The normalized-name generated-column expression is specific to the chosen H2 database. With `ddl-auto=update`, H2 computes keys for existing rows when the column is added. If existing records have conflicting normalized names, merge or rename them before upgrading; schema errors stop startup instead of silently leaving the constraint unenforced. Porting to a different database requires adapting this column definition.

Car list queries fetch only the to-one manufacturer/dealership relationships with the paginated results. Features are batch-loaded in groups of 100 (the maximum page size). A regression test verifies at most three SQL statements for a full page: results, count, and features. Collection fetch joins are not used for paginated queries.

## API

The API base URL is `http://localhost:8080/api`. Paths in the table are relative to that URL. All API bodies use `application/json`. Catalog reads are public. `POST`, `PUT`, `DELETE`, and `GET /api/profile` require HTTP Basic credentials.

| Resource | Operations |
| --- | --- |
| `/manufacturers`, `/features`, `/dealerships` | GET paginated list, POST create |
| `/manufacturers/{id}`, `/features/{id}`, `/dealerships/{id}` | GET one, PUT full update, DELETE |
| `/cars` | GET paginated and filtered list, POST create with optional photo |
| `/cars/{id}` | GET one, PUT full details update, DELETE |
| `/cars/{id}/photo` | GET or PUT a photo using `contentType` and `data` |
| `/profile` | GET the authenticated username and authorities |

Creates return 201 with a `Location` header. Deletes return 204. Errors contain numeric `status` and a `message`. Field validation errors return 400 and include an `errors` map keyed by field. Malformed image data also returns 400. Missing or invalid credentials return 401, missing records return 404, conflicts return 409, and unsupported request formats return 415. A filesystem failure while saving a photo returns 500 with `Photo storage failed`.

Manufacturer/feature JSON: `name` (required, max 80), `description` (optional, max 500). Dealership JSON additionally requires `email` (max 120).

Car fields include `model` (required, max 100), `vin` (17 VIN characters excluding I/O/Q, normalized to uppercase), `modelYear` (1886–2100), `price` (USD, 0.01–9999999999.99, at most two decimals), `description` (optional, max 1000), `manufacturerId`, `dealershipId`, and `featureIds` (1–30 existing feature IDs). Send all required fields when replacing car details with `PUT /cars/{id}`. Use `PUT /cars/{id}/photo` to replace its photo.

Photo requests and responses use `contentType` (`image/jpeg` or `image/png`) and `data` (Base64). Include that object as `photo` when creating a car with a photo. Images must match their declared media type and fit within 5 MB decoded and 20 megapixels. Photos are stored under generated filenames. `photoPath` indicates that a car has a photo, which you can retrieve at `/api/cars/{id}/photo`.

Every list accepts zero-based `page`, `size` (default 10, maximum 100), and `sort=field,asc` or `sort=field,desc`. Repeat `sort` for multiple fields. Default sorting is by ID; ID also breaks ties. Allowed car sort fields: `id`, `model`, `modelYear`, `price`, `vin`. Other lists allow `id`, `name`. Responses contain `content`, `totalElements`, `totalPages`, `number`, and `size`.

Catalog lists support case-insensitive `name` filtering. Car lists combine `keyword` (model/manufacturer), `manufacturerId`, `dealershipId`, `featureId`, `minPrice`, and `maxPrice` filters.

### PowerShell examples

Run the app in a separate terminal. These PowerShell 7 examples use the editor's credentials and the IDs returned by the API.

```powershell
$base = 'http://localhost:8080/api'
$auth = @{Authentication='Basic'; Credential=(Get-Credential -UserName 'editor' -Message 'Car Shop editor'); AllowUnencryptedAuthentication=$true}
$json = @{ContentType='application/json'}
$manufacturer = Invoke-RestMethod "$base/manufacturers" @auth @json -Method Post -Body '{"name":"Toyota"}'
$feature = Invoke-RestMethod "$base/features" @auth @json -Method Post -Body '{"name":"Heated seats"}'
$dealership = Invoke-RestMethod "$base/dealerships" @auth @json -Method Post -Body '{"name":"Tbilisi Cars","email":"sales@example.com"}'

$details = @{model='Camry'; vin='1HGCM82633A004352'; modelYear=2024; price=24000; manufacturerId=$manufacturer.id; dealershipId=$dealership.id; featureIds=@($feature.id)}
$car = Invoke-RestMethod "$base/cars" @auth @json -Method Post -Body ($details | ConvertTo-Json)

Invoke-RestMethod "$base/cars?keyword=toyota&minPrice=10000&maxPrice=30000&page=0&size=5&sort=price,asc"
Invoke-RestMethod "$base/cars/$($car.id)"

$details.model = 'Camry Hybrid'
Invoke-RestMethod "$base/cars/$($car.id)" @auth @json -Method Put -Body ($details | ConvertTo-Json)

# Replace the example path with your PNG file.
$photoUrl = "$base/cars/$($car.id)/photo"
$photo = @{contentType='image/png'; data=[Convert]::ToBase64String([IO.File]::ReadAllBytes('C:/path/to/car.png'))}
Invoke-RestMethod $photoUrl @auth @json -Method Put -Body ($photo | ConvertTo-Json)
$download = Invoke-RestMethod $photoUrl
[IO.File]::WriteAllBytes('downloaded-car.png', [Convert]::FromBase64String($download.data))

Invoke-RestMethod "$base/profile" @auth
Invoke-RestMethod "$base/cars/$($car.id)" @auth -Method Delete
```


