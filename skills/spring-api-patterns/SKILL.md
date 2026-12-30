---
name: spring-api-patterns
description: Conventions for Spring Boot REST APIs in Java or Kotlin. Use whenever writing, editing, fixing, refactoring or reviewing code in a Spring API (controllers, services, repositories, entities, VOs/DTOs, scheduled jobs, config), not only when creating it. Covers package layout and shared libraries, @Transactional only on service entry methods, JpaRepository-only access (each repository returns only its own entity) with bidirectional mappings, join fetch and Pageable/Page pagination, services returning entities, record VOs with de(entity) and enum-typed fields, CONSTANT.equals(value) comparisons, class-Javadoc-only comments, an info log per endpoint, formatting (no blank lines in functions, no line breaks in =, conditions, ternary or Elvis), early return, and for loops instead of streams for side effects. Also for Portuguese requests: "criar endpoint", "corrigir bug no service", "refatorar", "nova entidade", "job agendado".
---

# Spring API patterns

A guide to keeping every Spring Boot API, in Java or Kotlin, shaped the same way: whoever opens a new API should find each thing where they would find it in any other one.

## Language

This skill is written in English, but the conversation and the code each keep their own language:

- **Reply in the user's language.** If the user writes in Portuguese, answer, explain and ask in Portuguese; if in English, in English. Don't switch because this guide is in English. When answering in Portuguese, use the Portuguese terms in the table below.
- **Javadoc follows the conversation.** The class Javadoc you write goes in the language the user is chatting in: Portuguese chat, Portuguese Javadoc; English chat, English Javadoc.
- **Names follow the project.** Class, method and variable names, log messages and message codes use the language already used in the project, whatever the chat language, so the codebase doesn't end up with mixed naming. A user chatting in English about a Portuguese-named codebase gets `ExemploService.buscarPorId` with an English Javadoc. In a new project with no code yet, ask which language to use for names, or follow the shared libraries if there are any.
- **Package names are fixed** in both languages: `controller`, `service`, `repository`, `vo`/`dto`, `config`, `advice`, `interceptor`, `cron`, `procedures`, `entity`. They are never translated (no `servico`, `entidade`, `services`).

| English | Português |
|---|---|
| shared library | lib compartilhada |
| main class | classe principal |
| base package | pacote base |
| entity | entidade |
| scheduled job | job agendado |
| message code | código de mensagem |
| stored procedure | procedure |
| subpackage by topic | subpacote por assunto |

The [examples/](examples/api/exemplo/) have Portuguese identifiers and English Javadoc. Copy their **structure** (annotations, injection, logging, Javadoc placement), not their language: apply the two rules above to decide the language of what you write.

## Comments

**The only comment in a class is its Javadoc, at the top, above the annotations** (`@RestController`, `@Service`…). It says what the class is and, when needed, why it exists in that shape.

Don't write anything else: no `//` comments, no Javadoc on methods, fields or constants, no trailing comments at the end of a line. Code explains itself through clear names. If a developer needs a specific note somewhere, they add it themselves. When editing an existing class, leave the comments already there alone, and don't add new ones.

```java
/** Business rules for the examples CRUD. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExemploService {
    ...
}
```

## Comparisons

**When comparing a value with a constant, the constant comes first and calls `equals`.** If the value is `null`, the result is `false` instead of a `NullPointerException`, and the flow goes on.

```java
EnumExemplo.VALOR.equals(exemplo.getTipo())
Boolean.TRUE.equals(exemplo.getAtivo())
"S".equals(exemplo.getIndicador())
QUANTIDADE_PADRAO.equals(item.getQuantidade())
```

- **Never `==` or `!=` between objects** (`String`, `Integer`, `Long`, `Boolean`, enums, `BigDecimal`): `==` compares references, and for `Integer`/`Long` it only happens to work between -128 and 127. Enums also use `CONSTANTE.equals(valor)`, for a single style.
- **A literal number becomes a typed constant**, so it has an `equals` to call: `private static final Integer QUANTIDADE_PADRAO = 5;`, then `QUANTIDADE_PADRAO.equals(item.getQuantidade())`. Never `item.getQuantidade() == 5`, which unboxes and throws on `null`.
- **Negation keeps the constant first:** `!EnumExemplo.VALOR.equals(exemplo.getTipo())`.
- **Two values, neither of them a constant:** `Objects.equals(a, b)`.
- **Enums are compared as enums, never through `.name()`.** A VO/DTO field that holds an enum value is typed as the enum, not `String`: Jackson turns the JSON string (`"CONCLUIDO"`) into the enum when reading the request and back into a string when writing the response, and `@ModelAttribute` does the same for query parameters. So the comparison is `SituacaoExemplo.CONCLUIDO.equals(exemploVO.situacao())`, not `SituacaoExemplo.CONCLUIDO.name().equals(exemploVO.situacao())` with a `String` field. An unknown value is rejected with `400` when the request is read, and the code gets the enum's own methods and fields.
- **`BigDecimal`:** `equals` also compares the scale (`1.0` ≠ `1.00`), so compare with `compareTo` after a null check: `valor != null && BigDecimal.ZERO.compareTo(valor) == 0`.

This doesn't apply to `== null` / `!= null` checks, to primitives (`int`, `long`, `boolean`), or to `<`, `>`, `<=`, `>=` after a null check.

## Logging and formatting

These rules hold in Java and in Kotlin APIs. Some only exist in Kotlin syntax, as marked. If the project enforces them with a linter (custom detekt or Checkstyle rules), the linter's configuration wins where they differ.

### Logging in controllers

- **Every `@RestController` has a logger created with its own class.** Kotlin: `private val logger = LoggerFactory.getLogger(ExemploController::class.java)`. Java: Lombok `@Slf4j` (it generates the same thing), or `private static final Logger logger = LoggerFactory.getLogger(ExemploController.class)` if the project doesn't use Lombok.
- **Every endpoint (`@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PatchMapping`, `@RequestMapping` on a method) logs at `info` as its first line**, in the `Class.method(args)` format: `log.info("ExemploController.buscarPorId({})", id)`. Methods with no body, such as Feign client interfaces, are exempt.

### Function bodies

| Rule | Applies to | Wrong | Right |
|---|---|---|---|
| No expression-body functions | Kotlin | `fun total() = itens.size` | `fun total(): Int { return itens.size }` |
| No blank lines inside a function, including lambdas and inner blocks. A line with a comment doesn't count as blank | Java, Kotlin | a blank line between two statements | statements on consecutive lines |

Blank lines still separate members of a class (fields, constructors, methods).

### Line breaks

| Rule | Applies to | Instead |
|---|---|---|
| The value starts on the same line as `=`. Only exception: a `"""..."""` text block | Java, Kotlin | `val nome = exemplo.nome`, never `val nome =` followed by the value on the next line |
| The condition of `if`, `while` and `when` (`switch` in Java) doesn't break across lines | Java, Kotlin | If it gets long, extract booleans first: `val nomeValido = ...` then `if (nomeValido && ativo)` |
| The Elvis operator `?:` doesn't break across lines | Kotlin | If it doesn't fit on one line, use an `if` with early return |
| The ternary `? :` doesn't break across lines | Java | If it doesn't fit on one line, use an `if` with early return |
| `return` is the first thing on its line | Java, Kotlin | No `if (x) return y` on one line and no `?: return`. Write the `if` with a block and `return` on its own line |

### Early return

**Prefer early return over `if/else`.** Handle the special case first and leave the method with `return` or `throw`; the main path follows without an `else` and without extra indentation.

- No `else` after a block that ends in `return` or `throw`.
- Several conditions become a sequence of guard clauses at the top of the method, not nested `if/else`.
- When a value depends on a condition, extract a small method that returns early, instead of declaring a variable and assigning it in both branches.

```java
private String validarNome(String nome, Long idAtual) {
    String nomeNormalizado = StringUtils.normalizeSpace(nome);
    if (StringUtils.isBlank(nomeNormalizado)) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "exemplo.nome.obrigatorio");
    }
    if (existeNomeDuplicado(nomeNormalizado, idAtual)) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, "exemplo.nome.duplicado|" + nomeNormalizado);
    }
    return nomeNormalizado;
}

private boolean existeNomeDuplicado(String nome, Long idAtual) {
    if (idAtual == null) {
        return exemploRepository.existsByNomeIgnoreCase(nome);
    }
    return exemploRepository.existsByNomeIgnoreCaseAndIdNot(nome, idAtual);
}
```

The same in Kotlin:

```kotlin
private fun existeNomeDuplicado(nome: String, idAtual: Long?): Boolean {
    if (idAtual == null) {
        return exemploRepository.existsByNomeIgnoreCase(nome)
    }
    return exemploRepository.existsByNomeIgnoreCaseAndIdNot(nome, idAtual)
}
```

`if/else` stays only where both branches keep going in the same method and neither ends it.

### Loops and streams

**Use a stream only for a transformation whose result is the point**: a value the method returns or assigns, built with `filter`, `map`, `collect`/`toList`. Inside a method, when the work is a side effect (adding to a list, changing entities, calling another service), use a plain `for`.

```java
public List<Exemplo> listarAtivos(List<Exemplo> exemplos) {
    return exemplos.stream()
        .filter(exemplo -> Boolean.TRUE.equals(exemplo.getAtivo()))
        .toList();
}

for (ItemExemploVO itemVO : itensVO) {
    exemplo.getItens().add(montarItem(exemplo, itemVO));
}
```

- No `forEach` with side effects (`lista.forEach(item -> outraLista.add(...))`, `.forEach(service::processar)`): write the `for`.
- No stream built just to feed another collection or to run a loop body with several statements.
- When a stream gets long or needs a multi-line lambda, it's a sign to use a `for` or extract a method.

## Before writing code

1. **Read the main class**, the one annotated with `@SpringBootApplication`. The packages in `scanBasePackages` and `@EntityScan` that are not the API's own base package point to **shared libraries**: of entities, of POJOs (VOs/DTOs), of clients, of utilities. They decide where a new class should live. See [Shared libraries](references/package-structure.md#shared-libraries-reading-entityscan-and-scanbasepackages).
2. **Confirm in the build** (`build.gradle`, `settings.gradle` or `pom.xml`) which dependency provides each of those packages.
3. **List the packages that already exist.** In an existing API, **its structure wins**: follow what is already there, including the name of the POJO package (`vo` or `dto`), and use this guide to decide where new things go.
4. Check the reference for the topic:

| Topic | Reference |
|---|---|
| Package structure, role of each package, shared libraries, when to create `entity` | [references/package-structure.md](references/package-structure.md) |

The [examples/](examples/api/exemplo/) folder holds a sample API (`api.exemplo`, which uses the fictitious libraries `lib.exemplo.*`) built around a single generic resource, `Exemplo`, with a full CRUD (list, read, create, update, delete), in the same package tree. When writing new examples, keep them domain-neutral: no names that reveal a real business. When creating a class of some kind, open the example in the matching package and follow the same shape: annotations, injection, logging, Javadoc.

## Structure summary

Every package sits directly under the application's base package (the main class's package):

```
<base.package>/
├── advice/        centralized exception handling (@RestControllerAdvice)
├── config/        @Configuration classes (CORS, MVC, messages, scheduling)
├── controller/    REST endpoints (@RestController), thin; turns entities into VOs via vo/
├── cron/          scheduled jobs (@Scheduled)
├── entity/        JPA entities, ONLY if there is no entity library
├── interceptor/   HandlerInterceptor (authentication, auditing)
├── procedures/    stored procedure calls (SimpleJdbcCall): the only JDBC allowed
├── repository/    JpaRepository interfaces, each returning only its own entity: the only way to reach the database; related entities come by join fetch, not extra queries; pagination only with Pageable → Page<T>
├── service/       business rules; @Transactional only on entry methods (writes: rollbackFor = Throwable.class; reads: readOnly = true)
├── vo/ or dto/    API input and output records (one name per project), each with a static de(entity)
└── <Name>Application.java
```

### Where each class goes when there are shared libraries

| Kind of class | Is there a library for it in `@EntityScan` / `scanBasePackages`? | Where it goes |
|---|---|---|
| JPA entity | Yes (library in `@EntityScan`) | In the library. Don't create `entity` |
| JPA entity | No, and there is no `@EntityScan` | `<base.package>/entity` |
| VO/DTO shared between services | Yes (VO/DTO library) | In the library |
| VO/DTO used only by this API | Either way | `<base.package>/vo` (or `dto`) |
| Client for another service | Yes (client library) | In the library |

Changing a shared library requires publishing a new version of it before the API goes up in a shared environment. Details and mixed cases in [references/package-structure.md](references/package-structure.md).
