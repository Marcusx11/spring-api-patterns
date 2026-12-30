# Package structure

## Standard structure

```
src/main/java/<base/package>/
├── advice/
├── config/
├── controller/
├── cron/
├── entity/          (conditional)
├── interceptor/
├── procedures/
├── repository/
├── service/
├── vo/ or dto/
└── <Name>Application.java
```

Names are **singular and lowercase**, except `procedures`, which is plural by convention. Don't use variants such as `controllers`, `services`, `model`, `domain`, `handler` or `exception` for the same roles, and don't translate them (`servico`, `entidade`).

Create each package **when its first class arrives**. Don't leave an empty package just to complete the structure: an API with no scheduled job has no `cron`, and one with no procedure has no `procedures`.

The [`examples/`](../examples/api/exemplo/) folder reproduces this tree with a sample API. Its base package is `api.exemplo`, and it uses four fictitious libraries: `lib.exemplo.entidade`, `lib.exemplo.vo`, `lib.exemplo.client` and `lib.exemplo.util`. The classes are there to show the pattern and don't compile on their own: the libraries don't exist and some dependencies between them were left out. Their identifiers are in Portuguese and their Javadoc in English; in a project, follow the rules in *Language* in [SKILL.md](../SKILL.md).

## Shared libraries: reading `@EntityScan` and `scanBasePackages`

In a microservice ecosystem, entities, POJOs (VOs/DTOs), HTTP clients and utilities often live in **shared libraries** rather than inside the API. Before creating any of these classes, find out whether the API uses a library of that kind. The main class is the first place to look:

```java
@EntityScan({"lib.exemplo.entidade"})
@SpringBootApplication(
    scanBasePackages = {"api.exemplo", "lib.exemplo.entidade", "lib.exemplo.vo", "lib.exemplo.client", "lib.exemplo.util"})
public class ApiExemploApplication { ... }
```

Full example: [ApiExemploApplication.java](../examples/api/exemplo/ApiExemploApplication.java).

**How to read it:**
- **`scanBasePackages`**: everything that is not the API's own base package (`api.exemplo`) is a library whose beans it uses. The package name tells its role: `entidade`, `entity` or `domain` mean entities; `vo` or `dto`, POJOs; `client` or `feign`, clients; `util` or `commons`, utilities.
- **`@EntityScan`**: lists exactly where the JPA entities are. When the annotation is present, Spring looks for entities **only** in those packages and stops scanning the main class's package.
- **Other annotations give the same hint:** `@EnableJpaRepositories(basePackages = ...)` shows where the repositories are and `@EnableFeignClients(basePackages = ...)` shows where the clients are.
- **Confirm in the build.** Look in `build.gradle`, `settings.gradle` (`includeBuild` of sibling projects) or `pom.xml` for the dependency that provides each package. That is where you learn the artifact name and whether it is a local project or a published dependency.

**What to do with it:**

| Kind of class | Situation | Where it goes |
|---|---|---|
| JPA entity | There is an entity library in `@EntityScan` | In the library. Don't create `entity` |
| JPA entity | There is no library and no `@EntityScan` | `<base.package>/entity` |
| JPA entity | `@EntityScan` points to a library, but the entity matters only to this API | Preferably in the library. If it stays local, see the [mixed case](#when-to-create-entity) |
| VO/DTO | The contract is exchanged with other services and there is a VO/DTO library | In the library |
| VO/DTO | The contract belongs only to this API (request/response of its own endpoints) | `<base.package>/vo` or `dto` |
| HTTP client | There is a client library | In the library |
| Generic utility | There is a utility library and the utility serves other services | In the library |

Changing a shared library requires **publishing a new version of it** before the API goes up in a shared environment. Compiling locally, especially in a composite build, is not enough.

If the main class declares nothing beyond its own package and the build brings no libraries of this kind, the API is self-contained: entities, POJOs and clients all live inside it, in the packages below.

## Role of each package

### `advice`
The `@RestControllerAdvice` that turns exceptions into HTTP responses with a standard body. Usually a single class, for example `RestResponseEntityExceptionHandler`. No controller handles exceptions with `try/catch` to build an error response: it throws the exception and lets the advice answer.

Example: [advice/RestResponseEntityExceptionHandler.java](../examples/api/exemplo/advice/RestResponseEntityExceptionHandler.java). Note three things:
- There is one `@ExceptionHandler` per exception type, and all of them answer with the same `ApiError`.
- The text is resolved from a **message code** (`mensagemResolver.resolver("servico.temporariamente.indisponivel")`) and is not written in the code.
- Integration failures are translated into status codes: a 5xx from the upstream service becomes `502`, and a service that is down becomes `503`.

### `config`
`@Configuration` classes: CORS, `WebMvcConfigurer` (interceptor registration and exempt routes), messages, beans for third-party clients, scheduling (`@EnableScheduling`, ShedLock). One class per topic, with the name ending in `Config` or `Configuration`.

Examples:
- [config/CorsConfig.java](../examples/api/exemplo/config/CorsConfig.java): the origins come from a property (`${allowed-origins}`) and are not hard-coded.
- [config/WebMvcConfig.java](../examples/api/exemplo/config/WebMvcConfig.java): registers the interceptor and keeps the routes exempt from authentication in one place. A public business route is declared in code, from the controller's constant, so it can't come into existence through external configuration alone; the class Javadoc says why.
- [config/MensagensConfig.java](../examples/api/exemplo/config/MensagensConfig.java): the `MessageSource` for `mensagens.properties` and the code resolver used by the advice.

### `controller`
`@RestController` with the `Controller` suffix. It is thin: logs the call, calls the service and returns a `ResponseEntity`. It doesn't access repositories or hold business rules.

**Converting to VO happens here.** The service returns entities, and the controller turns it into the response VO when it returns. The conversion code itself lives in the VO, as a static `de(entity)` method (see [`vo` or `dto`](#vo-or-dto)), never in the controller or the service. An entity is never the body of a response.

Examples:
Example: [controller/ExemploController.java](../examples/api/exemplo/controller/ExemploController.java), a full CRUD. Note:
- `@RequestMapping` with the resource in the plural (`/exemplos`), kept in a constant.
- One method per operation, each logging in the `Class.method(param)` format, with explicit `produces`/`consumes`, a call to the service and the conversion of the returned entity to a VO:

| Operation | Mapping | Response |
|---|---|---|
| List | `GET /exemplos` with filters via `@ModelAttribute` VO, plus `Pageable` | `200` with `Page<VO>` |
| Read | `GET /exemplos/{id}` | `200` with the VO |
| Create | `POST /exemplos` with `@RequestBody` | `201` with the created VO |
| Update | `PUT /exemplos/{id}` with `@RequestBody` | `200` with the updated VO |
| Delete | `DELETE /exemplos/{id}` | `204` with no body |

- A "not found" or invalid input is never handled here: the service throws and the advice answers.
- The one anonymous route (`ROTA_RESUMO_PUBLICO`) is exposed as a constant, which `WebMvcConfig` references.

### `cron`
Components with `@Scheduled` methods. The job only triggers: it delegates the work to a service and holds no business rules. `Cron` prefix in the name.

Example: [cron/CronExemplo.java](../examples/api/exemplo/cron/CronExemplo.java). Note that it uses `@SchedulerLock` (ShedLock) so it doesn't run on two replicas at once, is only enabled by a property, delegates to the service in one line and catches the exception so an error doesn't bring down the scheduler.

### `entity` (conditional)
JPA entities (`@Entity`). See [When to create `entity`](#when-to-create-entity).

### `interceptor`
`HandlerInterceptor` implementations (authentication, auditing, request context). Their registration and the list of exempt routes live in `config`, not in the interceptor itself.

Example: [interceptor/AutenticacaoTokenInterceptor.java](../examples/api/exemplo/interceptor/AutenticacaoTokenInterceptor.java). Note that it lets the `OPTIONS` preflight through, delegates token validation to a shared utility and, on failure, throws `ResponseStatusException(401)` for the advice to answer, instead of writing to the `response`.

### `procedures`
Stored procedure wrappers via `SimpleJdbcCall`, one per procedure, with the `Procedure` suffix. They isolate JDBC so the service calls a typed Java method.

This is the **only exception** to the rule that all database access goes through a `JpaRepository`. It covers stored procedures only: don't use `@Procedure` or `StoredProcedureQuery` for them, and don't use `SimpleJdbcCall` or any other JDBC class here for plain queries or updates.

Example: [procedures/ConsultaSituacaoExemploProcedure.java](../examples/api/exemplo/procedures/ConsultaSituacaoExemploProcedure.java). Its only public method (`executar(idExemplo)`) takes and returns Java types. Building the call and converting the result happen in private methods, and `withoutProcedureColumnMetaDataAccess()` avoids a metadata lookup on every execution.

### `repository`
Interfaces extending **`JpaRepository`**, with the `Repository` suffix. The entities they use may come from the entity library.

**Each repository returns only its own entity.** `XRepository extends JpaRepository<X, Long>` returns `X`, `Optional<X>`, `List<X>` or `Page<X>`, plus the `boolean` of an `exists`, the `long` of a `count` and the `int` of a `@Modifying` update, all about `X`. It never returns another entity, a field of another entity or a projection of it. To get `Y`, the query goes in `YRepository`, even when the filter is an attribute of `X`: the items of the examples with a given name are `ItemExemploRepository.findByExemploNome(nome)`, never a `select i from ItemExemplo i ...` inside `ExemploRepository`. And when `X` is already loaded, reach `Y` through `x.getYs()` instead of a new query (see [Related entities](#related-entities-map-both-sides-fetch-once)).

**All database access goes through a `JpaRepository`.** Don't use `JdbcTemplate`, `NamedParameterJdbcTemplate`, a hand-built `EntityManager` query or plain JDBC to read or write data, even for a single query. The one exception is calling stored procedures, which lives in [`procedures`](#procedures).

- **Insert and update:** load or build the entity, change it, and call `repository.save(entity)`. Call `save` explicitly on an update too, even though the entity is managed. Only the service entry method saves, once per root entity; related entities go by cascade (see [Transactions and saving](#transactions-and-saving)).
- **Delete:** `repository.delete(entity)` after loading it, so a missing id becomes a `404` in the service.
- **Queries:** a derived query while the name stays readable (`existsByNomeIgnoreCaseAndIdNot`). When it doesn't, `@Query` in JPQL, with named parameters and a method name that states the intent (`buscarPorFiltros`, where an optional filter becomes `:param is null or ...`).
- **Bulk update:** allowed as a `@Modifying` `@Query` method in the same repository (`inativarSemAtualizacaoDesde`), when changing many rows one entity at a time would make no sense. For a single record, prefer `save`.
- **Paginated queries:** always Spring Data's `org.springframework.data.domain.Pageable` in and `Page<T>` out. The controller receives `Pageable` as a parameter (Spring builds it from `page`, `size` and `sort` in the query string), passes it through the service, and the repository method takes it as its last parameter and returns `Page<Entity>`. No `page`/`size` parameters of your own, no `LIMIT`/`OFFSET` written in the query, no `subList` over a full list, and no custom page VO: the response is `Page<VO>`, built with `page.map(XxxVO::de)`.

#### Related entities: map both sides, fetch once

When two entities are related, **navigate the relationship in Java instead of querying the repository again.** Don't write repository methods such as `findByExemploId(idExemplo)` just to reach the children of an entity you already loaded.

- **Map both sides.** The child holds the foreign key with `@ManyToOne` + `@JoinColumn`; the parent has the collection with `@OneToMany(mappedBy = ...)`.
- **Load the root with what the use case needs**, in a single query: `left join fetch` in a `@Query`, or `@EntityGraph(attributePaths = "itens")`. Then work on `exemplo.getItens()` with plain Java (streams, filters, sums).
- **One collection per fetch join.** Fetching two `List` collections in the same query fails in Hibernate (`MultipleBagFetchException`); fetch the second one in another query on the same root, or map it as a `Set`.
- **Not with pagination.** A fetch join of a collection in a `Page` query makes Hibernate paginate in memory. For listings, keep the query without the fetch and set `spring.jpa.properties.hibernate.default_batch_fetch_size` (or `@BatchSize` on the collection), so the children of the whole page come in a few queries instead of one per row.
- A repository query on the child entity is still fine when the child is the subject of the use case, such as listing children across many parents with their own filters.

```java
@Entity
public class ItemExemplo {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_EXEMPLO")
    private Exemplo exemplo;
}

@Entity
public class Exemplo {

    @OneToMany(mappedBy = "exemplo", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemExemplo> itens = new ArrayList<>();
}
```

```java
@Query("select e from Exemplo e left join fetch e.itens where e.id = :id")
Optional<Exemplo> buscarComItensPorId(@Param("id") Long id);
```

Example: [repository/ExemploRepository.java](../examples/api/exemplo/repository/ExemploRepository.java). `ExemploService` loads every `Exemplo` it changes or returns through `buscarComItensPorId`, so it never calls a repository for the items.

### `service`
`@Service` classes with the `Service` suffix. They orchestrate repositories, procedures and clients of other services. All of the API's business rules live here.

#### Return types

**A service always returns entities**, both to the controller and to another service. It doesn't build response VOs; the controller converts the entity when it builds the response. A service still receives the request VO as input.

The controller converts outside the service's transaction, so reading a lazy relationship there (such as `exemplo.getItens()`) only works when it was already loaded or when `spring.jpa.open-in-view` is on (`true` by default in Spring Boot). Load what the response needs in the service, with the join fetch described in [Related entities](#related-entities-map-both-sides-fetch-once), instead of relying on lazy loading in the controller.

#### Transactions and saving

- **The transaction lives only on the entry method**: the service method the controller (or a cron job) calls. Methods that create, update or delete use `@Transactional(rollbackFor = Throwable.class)`; read methods use only `@Transactional(readOnly = true)`, without `rollbackFor`.
- **Services called from an entry method have no `@Transactional`.** They run inside the caller's transaction.
- **Only the entry method saves.** A called service may read through a repository, validate, build and change entities, but never calls `save` (or `delete`, or a `@Modifying` update).
- **Related entities are saved once, through the parent.** The entry method saves the root entity a single time, and the dependent entities go to the database by Hibernate's cascade. A called service only attaches children to the parent; it never saves the children separately.

The cascade is mapped on the parent entity (in the entity library, when there is one), with the child holding the owning side (both sides are shown in [Related entities](#related-entities-map-both-sides-fetch-once)):

```java
@OneToMany(mappedBy = "exemplo", cascade = CascadeType.ALL, orphanRemoval = true)
private List<ItemExemplo> itens = new ArrayList<>();
```

`orphanRemoval = true` makes removing an item from the list delete it, so replacing the list on an update needs no extra call.

#### Example

[service/ExemploService.java](../examples/api/exemplo/service/ExemploService.java), the CRUD's business rules, and [service/ItemExemploService.java](../examples/api/exemplo/service/ItemExemploService.java), which it calls. Note:
- Every public method of `ExemploService` is an entry point: `buscar`, `buscarPorId` and `contarAtivos` with `@Transactional(readOnly = true)`, and `criar`, `atualizar`, `excluir` and `inativarSemAtualizacao` with `@Transactional(rollbackFor = Throwable.class)`. `ItemExemploService` has no `@Transactional` and no repository.
- `criar` and `atualizar` ask `ItemExemploService.substituirItens` to attach the items to `Exemplo`, then call `exemploRepository.save(exemplo)` once; the items are persisted by the cascade.
- It normalizes and validates input and throws `ResponseStatusException` with a **message code**, not with text: `404 "exemplo.nao.encontrado"`, `400 "exemplo.nome.obrigatorio"`, and `409 "exemplo.nome.duplicado|<nome>"`, which carries a parameter in the `code|arg0` format resolved by `MensagensConfig`.
- Every method returns the entity (`Exemplo`, `Page<Exemplo>`), never a VO: conversion is the controller's job.
- Comparisons with a constant put the constant first: `Boolean.TRUE.equals(exemploVO.ativo())` treats a missing `ativo` as `false` without a `NullPointerException` (see *Comparisons* in [SKILL.md](../SKILL.md)).
- The only comment is the class Javadoc at the top; the method and constant names carry the rest (see *Comments* in [SKILL.md](../SKILL.md)).

When a service calls another service through a client, it also translates the upstream error into the right status when the advice's default (5xx → `502`) would mislead the caller, for example an upstream that answers `500` for a missing record.

### `vo` or `dto`
The API's input and output POJOs, written as Java **`record`s**. The API never exposes a JPA entity directly in its contract: the controller converts the entity returned by the service to a VO.

**Entity → VO conversion lives in the VO itself**, as a public static method `de(entity)`:

- It returns `null` when the entity is `null`, and otherwise builds the record from the entity's getters.
- A related entity is converted by its own VO: `ItemExemploVO.de(item)`, plus a static `deLista(itens)` that converts a list (empty list for `null`). The parent VO calls `deLista` for its collection.
- The controller calls it with what the service returns: `ExemploVO.de(exemploService.buscarPorId(id))`, or `page.map(ExemploVO::de)` for a page.
- No separate mapper classes: each VO knows how to build itself.

```java
public record ExemploVO(Long id, String nome, List<ItemExemploVO> itens) {

    public static ExemploVO de(Exemplo exemplo) {
        if (exemplo == null) {
            return null;
        }
        return new ExemploVO(exemplo.getId(), exemplo.getNome(), ItemExemploVO.deLista(exemplo.getItens()));
    }
}
```

Records are read through their accessors (`exemploVO.nome()`, not `getNome()`). Jackson and `@ModelAttribute` bind them through the canonical constructor, so request VOs need nothing extra.

**A field whose values come from an enum is typed as the enum**, never as `String`, even though the front end sends and receives it as a string. Jackson and `@ModelAttribute` convert between the two by the constant's name, so the VO carries `SituacaoExemplo situacao`, `de(entity)` copies the entity's enum as is, and comparisons are `SituacaoExemplo.CONCLUIDO.equals(vo.situacao())`, without `.name()` (see *Comparisons* in [SKILL.md](../SKILL.md)).

A VO with a `de(entity)` method must see the entity class. If the VO comes from a shared VO library that doesn't depend on the entity library, keep the API's own VO for the response in `vo` instead of adding that dependency to the library.

- **One name per project.** If the API already uses `vo`, keep `vo` and the `VO` suffix. If it uses `dto`, keep `dto` and the `DTO` suffix. Never both packages in the same project. In a new project with no convention, follow the suffix of the POJO library, if there is one. If there isn't, use `vo`.
- **Local or in the library:** see the table in [Shared libraries](#shared-libraries-reading-entityscan-and-scanbasepackages). In the examples, `SituacaoExemploVO`, imported from `lib.exemplo.vo`, is shared. The ones in `api.exemplo.vo` belong only to this API.

Examples:
- [vo/ExemploVO.java](../examples/api/exemplo/vo/ExemploVO.java): request and response record, with `de(Exemplo)` converting the entity and its items.
- [vo/ItemExemploVO.java](../examples/api/exemplo/vo/ItemExemploVO.java): the item record, with `de(ItemExemplo)` and `deLista(List<ItemExemplo>)`.
- [vo/ExemploFiltroVO.java](../examples/api/exemplo/vo/ExemploFiltroVO.java): the listing filters, a record bound from the query string by `@ModelAttribute`.
- [vo/ApiError.java](../examples/api/exemplo/vo/ApiError.java): the API's single error body, a record with an extra constructor used by the advice.

## Subpackages by topic

When a topic grows and gathers several classes that only make sense together, group them in a subpackage **inside the layer**, not in a feature package at the root:

```
controller/interno/          internal-use endpoints, kept apart from public ones
service/<topic>/             the services of one topic
repository/<topic>/          repositories for the same topic
vo/<topic>/                  VOs for the same topic
```

The subpackage name is the same in every layer where the topic appears. The sample API has a single resource, so it has no subpackages. The first split is always by layer, never `<base.package>/<topic>/{controller,service,...}`.

## When to create `entity`

**1. The API uses an entity library declared in `@EntityScan`.**
→ **Don't create `entity`.** A new entity goes into the library, so other services can use it too. That is why the sample API has no `entity` package.

**2. The API has no entity library and the main class has no `@EntityScan`.**
→ **Create `<base.package>/entity`.** Without `@EntityScan`, Spring Boot scans for entities from the main class's package, so `entity` is found with no extra configuration.

**3. Mixed case: `@EntityScan` points to a library, but the entity matters only to this API.**
Prefer putting it in the library. If there is a reason to keep it local, create `entity` and **add the local package to `@EntityScan`**. With the annotation present, Spring stops scanning the main class's package, and the local entity would be ignored:

```java
@EntityScan({"lib.exemplo.entidade", "api.exemplo.entity"})
```

Before deciding, check three things: the build dependencies, the main class's annotations (`@EntityScan`, `scanBasePackages`) and whether there is already an `@Entity` in the project and where it lives.
