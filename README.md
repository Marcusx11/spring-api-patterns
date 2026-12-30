# spring-api-patterns

A [Claude Code](https://claude.com/claude-code) plugin with a skill that keeps Spring Boot REST APIs, in Java or Kotlin, built the same way: same packages, same layering rules, same way of handling transactions, errors and VOs.

**[English](#english) · [Português](#português)**

---

## English

### What it is

`spring-api-patterns` is a skill: a folder with instructions (`SKILL.md`), a reference document and a sample API. Claude Code loads it on its own when you ask for something it covers, such as creating a Spring API, adding an endpoint, service, repository, entity, VO/DTO or scheduled job, or asking which package a class belongs in.

It works in English and Portuguese: Claude replies in the language you write in.

### Install it in your project (recommended)

The repository is a Claude Code **plugin** and its own **marketplace**, so installing and updating are one command each.

Install it **in the project** (`--scope project`), not globally. Claude Code reads the name and description of every available skill into context at the start of each session. A global install loads it into every project, even ones with no Spring API. At project scope it only loads where it applies, and the install is recorded in the project's `.claude/settings.json`, which goes into git with the code.

From the root of your Spring API, in a terminal:

```bash
claude plugin marketplace add Marcusx11/spring-api-patterns
claude plugin install spring-api-patterns@spring-api-patterns-marketplace --scope project
```

Or inside a Claude Code session (Claude Code 2.1.275 or later), in one step:

```text
/plugin install spring-api-patterns --marketplace Marcusx11/spring-api-patterns
```

and choose **Install for all collaborators on this repository (project scope)**.

Commit the change to `.claude/settings.json`. Each teammate still runs the install command once in their own clone: the settings file turns the plugin on for the project, but doesn't download it to their machine.

**Global install (not recommended):** the same `claude plugin install` command with `--scope user`.

### Updating

Every commit pushed to `main` is a new version. To get it:

```bash
claude plugin marketplace update spring-api-patterns-marketplace
```

or `/plugin` → **Marketplaces** → `spring-api-patterns-marketplace` → **Update marketplace**. In a session that is already open, run `/reload-plugins` afterwards; new sessions pick it up on their own.

**Automatic updates** are off by default for this marketplace, as for any marketplace outside Anthropic's. Turn them on in `/plugin` → **Marketplaces** → `spring-api-patterns-marketplace`, or for the whole team in the project's `.claude/settings.json`:

```json
{
  "extraKnownMarketplaces": {
    "spring-api-patterns-marketplace": {
      "source": { "source": "github", "repo": "Marcusx11/spring-api-patterns" },
      "autoUpdate": true
    }
  }
}
```

### How to use it

Open Claude Code in the API's folder and ask normally. The skill loads when the request matches:

- "Create a CRUD endpoint for `Produto`"
- "Add a scheduled job that deactivates old records"
- "Where should this new entity go?"
- "Crie um service que duplica um `Exemplo`" (Portuguese works too)

You can also invoke it explicitly with `/spring-api-patterns:spring-api-patterns` (plugin skills are prefixed with the plugin name). To check that Claude Code sees it, type `/` and look for it in the list.

Before writing code, the skill makes Claude read the main class (`@SpringBootApplication`, `@EntityScan`, `scanBasePackages`) and the build file to find the shared libraries, and follow the structure the API already has.

### Make sure it is always applied

Claude Code always has the skill's name and description in context, but it only reads the rules when it decides a request matches. For a quick bug fix or refactor it may not open the skill at all. To make the rules apply in every session, add this to a `CLAUDE.md` at the root of the API (Claude Code reads that file at the start of every session):

```markdown
## Spring API patterns

Before writing, editing, fixing or reviewing any Java or Kotlin code in this API, use the
`spring-api-patterns:spring-api-patterns` skill and follow it. Where this API's
existing package structure differs from the skill, keep the existing structure.

These rules always apply, even when the skill isn't loaded:
- Compare with a constant by calling equals on the constant:
  `EnumExemplo.VALOR.equals(entidade.getTipo())`. Never `==` between objects.
- Enum fields in VOs/DTOs are typed as the enum, not String; compare without `.name()`.
- The only comment in a class is its Javadoc, above the annotations. No `//`,
  no Javadoc on methods or fields.
- `@Transactional` only on the service method the controller calls:
  `rollbackFor = Throwable.class` on create/update/delete, `readOnly = true` on reads.
- Database access only through `JpaRepository`; stored procedures are the only exception.
- Related entities: map both sides and load the root with a join fetch; navigate the
  collection in Java instead of calling a repository for the children.
- Services return entities; the controller converts them with the VO's static `de(entity)`.
- No blank lines inside functions. No line break after `=`, in a condition, in a
  ternary or in `?:`. Every endpoint starts with `log.info("Class.method(args)")`.
- Prefer early return over `if/else`: handle the special case first and leave the method.
- Streams only for a transformation the method returns; a plain `for` for side effects.
```

Commit the `CLAUDE.md` so the whole team gets it.

### Architecture patterns

**Packages**, all directly under the base package:

```
<base.package>/
├── advice/        centralized exception handling (@RestControllerAdvice)
├── config/        @Configuration classes (CORS, MVC, messages, scheduling)
├── controller/    REST endpoints, thin; turn entities into VOs
├── cron/          scheduled jobs (@Scheduled + ShedLock), delegate to a service
├── entity/        JPA entities, only if there is no shared entity library
├── interceptor/   HandlerInterceptor (authentication, auditing)
├── procedures/    stored procedure calls (SimpleJdbcCall)
├── repository/    JpaRepository interfaces
├── service/       business rules and transactions
└── vo/ or dto/    request/response records, one name per project
```

**Rules:**

| Topic | Rule |
|---|---|
| Shared libraries | Read `@EntityScan` / `scanBasePackages`. Entities, shared VOs and clients go in their library, not in the API |
| Controller | Logs, calls the service, converts the returned entity to a VO, returns `ResponseEntity`. No business rules, no repository |
| Service return | Always returns **entities**, to the controller or to another service |
| Transactions | `@Transactional` only on the service method the controller (or cron) calls. Create/update/delete: `rollbackFor = Throwable.class`. Reads: `readOnly = true` only |
| Called services | No `@Transactional` and never save. They build and validate entities inside the caller's transaction |
| Saving | Only the entry method saves, once per root entity, with `repository.save`. Related entities are persisted by Hibernate cascade |
| Related entities | Map both sides (`@ManyToOne` + `@JoinColumn` on the child, `@OneToMany(mappedBy)` on the parent), load the root with `left join fetch` or `@EntityGraph`, and work on the collection in Java. No repository method just to fetch the children of an entity already loaded |
| Database access | Only through `JpaRepository` (derived queries, JPQL `@Query`, `@Modifying` for bulk updates). No `JdbcTemplate` or plain JDBC. The only exception: stored procedures in `procedures/` |
| One entity per repository | `XRepository` returns only `X` (`X`, `Optional<X>`, `List<X>`, `Page<X>`, plus `exists`/`count`/`@Modifying` results about `X`). To get `Y`, query `YRepository`, even when filtering by an attribute of `X` |
| Pagination | Always Spring Data's `Pageable` in and `Page<T>` out: the controller receives `Pageable`, the repository returns `Page<Entity>`, the response is `page.map(XxxVO::de)`. No own `page`/`size` parameters, `LIMIT`/`OFFSET` or in-memory `subList` |
| VOs | Java `record`s. Conversion is a static `de(entity)` method in the VO itself (returns `null` for `null`), plus `deLista(list)` for collections. No mapper classes |
| Errors | Throw `ResponseStatusException` with a **message code** (`"exemplo.nao.encontrado"`), never text. The advice resolves it from `mensagens.properties` |
| Comparisons | Constant first, with `equals`: `EnumExemplo.VALOR.equals(entity.getTipo())`, `Boolean.TRUE.equals(...)`, `QUANTIDADE_PADRAO.equals(...)`. A `null` value gives `false`, not an exception. Never `==` between objects. Enum fields in VOs are typed as the enum, so no `.name()` |
| Comments | Only the class Javadoc, above the annotations. No `//`, no method or field Javadoc |
| Controller logging | Every controller has a logger of its own class; every endpoint starts with `log.info("Class.method(args)")`. Feign interfaces are exempt |
| Formatting | No blank lines inside functions. No line break after `=`, in `if`/`while`/`when` conditions, in a ternary or in `?:`. `return` starts its line. Prefer early return (guard clauses) over `if/else`. Streams only for a returned transformation (`filter`/`map`); a plain `for` for side effects such as adding to a list. Kotlin: no expression-body functions (`fun f() = x`) |
| Language | Javadoc follows the chat language; names, logs and message codes follow the project's language |

The full rules, with the reasons behind them, are in [`references/package-structure.md`](skills/spring-api-patterns/references/package-structure.md).

### The code examples

[`skills/spring-api-patterns/examples/`](skills/spring-api-patterns/examples/api/exemplo/) holds a sample API (`api.exemplo`) with one generic resource, `Exemplo`, and a full CRUD. It uses fictitious shared libraries (`lib.exemplo.*`), so it doesn't compile on its own: it is a reference to copy from, not a project to run.

| To write a… | Start from |
|---|---|
| Main class | [`ApiExemploApplication.java`](skills/spring-api-patterns/examples/api/exemplo/ApiExemploApplication.java) |
| Controller (CRUD, pagination, public route) | [`controller/ExemploController.java`](skills/spring-api-patterns/examples/api/exemplo/controller/ExemploController.java) |
| Service (transactions, validation, message codes) | [`service/ExemploService.java`](skills/spring-api-patterns/examples/api/exemplo/service/ExemploService.java) |
| Service called by another service (no transaction, cascade) | [`service/ItemExemploService.java`](skills/spring-api-patterns/examples/api/exemplo/service/ItemExemploService.java) |
| Repository | [`repository/ExemploRepository.java`](skills/spring-api-patterns/examples/api/exemplo/repository/ExemploRepository.java) |
| VO record with `de(entity)` | [`vo/ExemploVO.java`](skills/spring-api-patterns/examples/api/exemplo/vo/ExemploVO.java), [`vo/ItemExemploVO.java`](skills/spring-api-patterns/examples/api/exemplo/vo/ItemExemploVO.java) |
| Exception handling | [`advice/RestResponseEntityExceptionHandler.java`](skills/spring-api-patterns/examples/api/exemplo/advice/RestResponseEntityExceptionHandler.java), [`vo/ApiError.java`](skills/spring-api-patterns/examples/api/exemplo/vo/ApiError.java) |
| Configuration | [`config/`](skills/spring-api-patterns/examples/api/exemplo/config/) |
| Scheduled job | [`cron/CronExemplo.java`](skills/spring-api-patterns/examples/api/exemplo/cron/CronExemplo.java) |
| Interceptor | [`interceptor/AutenticacaoTokenInterceptor.java`](skills/spring-api-patterns/examples/api/exemplo/interceptor/AutenticacaoTokenInterceptor.java) |
| Stored procedure | [`procedures/ConsultaSituacaoExemploProcedure.java`](skills/spring-api-patterns/examples/api/exemplo/procedures/ConsultaSituacaoExemploProcedure.java) |

The examples use Portuguese identifiers and English Javadoc. Copy their structure; in your project, names follow the project's language.

---

## Português

### O que é

`spring-api-patterns` é uma skill: uma pasta com instruções (`SKILL.md`), um documento de referência e uma API de exemplo. O Claude Code carrega a skill sozinho quando você pede algo que ela cobre, como criar uma API Spring, adicionar endpoint, service, repository, entidade, VO/DTO ou job agendado, ou perguntar em que pacote uma classe deve ficar.

Funciona em português e em inglês: o Claude responde no idioma em que você escreve.

### Instale no projeto (recomendado)

O repositório é um **plugin** do Claude Code e também o seu próprio **marketplace**, então instalar e atualizar é um comando cada.

Instale **no projeto** (`--scope project`), não globalmente. No início de cada sessão, o Claude Code coloca no contexto o nome e a descrição de todas as skills disponíveis. Instalada globalmente, a skill entra em todos os projetos, mesmo nos que não têm API Spring. No escopo do projeto, ela só carrega onde faz sentido, e a instalação fica registrada no `.claude/settings.json` do projeto, que vai para o git junto com o código.

Na raiz da sua API Spring, no terminal:

```bash
claude plugin marketplace add Marcusx11/spring-api-patterns
claude plugin install spring-api-patterns@spring-api-patterns-marketplace --scope project
```

Ou dentro de uma sessão do Claude Code (versão 2.1.275 ou mais nova), num passo só:

```text
/plugin install spring-api-patterns --marketplace Marcusx11/spring-api-patterns
```

e escolha **Install for all collaborators on this repository (project scope)**.

Faça commit da alteração no `.claude/settings.json`. Cada pessoa do time ainda roda o comando de instalação uma vez no próprio clone: o arquivo de configuração liga o plugin no projeto, mas não baixa ele na máquina de ninguém.

**Instalação global (não recomendada):** o mesmo `claude plugin install` com `--scope user`.

### Atualizando

Cada commit enviado para o `main` é uma versão nova. Para receber:

```bash
claude plugin marketplace update spring-api-patterns-marketplace
```

ou `/plugin` → **Marketplaces** → `spring-api-patterns-marketplace` → **Update marketplace**. Numa sessão que já está aberta, rode `/reload-plugins` depois; sessões novas já pegam a versão nova sozinhas.

A **atualização automática** vem desligada neste marketplace, como em qualquer marketplace que não seja da Anthropic. Ligue em `/plugin` → **Marketplaces** → `spring-api-patterns-marketplace`, ou para o time inteiro no `.claude/settings.json` do projeto:

```json
{
  "extraKnownMarketplaces": {
    "spring-api-patterns-marketplace": {
      "source": { "source": "github", "repo": "Marcusx11/spring-api-patterns" },
      "autoUpdate": true
    }
  }
}
```

### Como usar

Abra o Claude Code na pasta da API e peça normalmente. A skill carrega quando o pedido se encaixa:

- "Crie um CRUD para `Produto`"
- "Adicione um job agendado que inative registros antigos"
- "Onde fica essa entidade nova?"
- "Create a service that duplicates an `Exemplo`" (inglês também funciona)

Também dá para chamar direto com `/spring-api-patterns:spring-api-patterns` (skills de plugin levam o nome do plugin como prefixo). Para conferir se o Claude Code está enxergando a skill, digite `/` e procure por ela na lista.

Antes de escrever código, a skill faz o Claude ler a classe principal (`@SpringBootApplication`, `@EntityScan`, `scanBasePackages`) e o arquivo de build para achar as libs compartilhadas, e seguir a estrutura que a API já tem.

### Garanta que ela seja sempre aplicada

O Claude Code sempre tem o nome e a descrição da skill no contexto, mas só lê as regras quando decide que o pedido tem a ver com ela. Numa correção rápida de bug ou num refactor, ele pode nem abrir a skill. Para as regras valerem em toda sessão, coloque isto num `CLAUDE.md` na raiz da API (o Claude Code lê esse arquivo no início de toda sessão):

```markdown
## Padrões de API Spring

Antes de escrever, editar, corrigir ou revisar qualquer código Java ou Kotlin desta API, use a
skill `spring-api-patterns:spring-api-patterns` e siga o que ela diz. Onde a estrutura
de pacotes que esta API já tem for diferente da skill, mantenha a estrutura existente.

Estas regras valem sempre, mesmo quando a skill não for carregada:
- Comparação com constante chama equals na constante:
  `EnumExemplo.VALOR.equals(entidade.getTipo())`. Nunca `==` entre objetos.
- Campo de enum em VO/DTO é tipado como o enum, não String; compare sem `.name()`.
- O único comentário de uma classe é o Javadoc dela, acima das anotações. Sem `//`,
  sem Javadoc em métodos ou campos.
- `@Transactional` só no método do service chamado pelo controller:
  `rollbackFor = Throwable.class` em criar/editar/excluir, `readOnly = true` em leituras.
- Acesso a banco só via `JpaRepository`; stored procedures são a única exceção.
- Entidades relacionadas: mapeie os dois lados e carregue a raiz com join fetch; navegue
  pela coleção em Java em vez de chamar um repository para os filhos.
- Services devolvem entidades; o controller converte com o `de(entidade)` estático do VO.
- Sem linha em branco dentro de função. Sem quebra de linha depois do `=`, em condição,
  em ternário ou em `?:`. Todo endpoint começa com `log.info("Classe.metodo(args)")`.
- Prefira early return a `if/else`: trate o caso especial primeiro e saia do método.
- Stream só para uma transformação que o método devolve; `for` comum para efeitos colaterais.
```

Faça commit do `CLAUDE.md` para o time inteiro ter as regras.

### Padrões de arquitetura

**Pacotes**, todos direto sob o pacote base:

```
<pacote.base>/
├── advice/        tratamento centralizado de exceções (@RestControllerAdvice)
├── config/        classes @Configuration (CORS, MVC, mensagens, agendamento)
├── controller/    endpoints REST, finos; convertem entidades em VOs
├── cron/          jobs agendados (@Scheduled + ShedLock), delegam a um service
├── entity/        entidades JPA, só se não houver lib de entidades
├── interceptor/   HandlerInterceptor (autenticação, auditoria)
├── procedures/    chamadas de stored procedures (SimpleJdbcCall)
├── repository/    interfaces JpaRepository
├── service/       regras de negócio e transações
└── vo/ ou dto/    records de entrada e saída, um nome só por projeto
```

**Regras:**

| Assunto | Regra |
|---|---|
| Libs compartilhadas | Ler `@EntityScan` / `scanBasePackages`. Entidades, VOs compartilhados e clients ficam na lib, não na API |
| Controller | Loga, chama o service, converte a entidade retornada em VO e devolve `ResponseEntity`. Sem regra de negócio, sem repository |
| Retorno do service | Sempre devolve **entidades**, para o controller ou para outro service |
| Transações | `@Transactional` só no método do service chamado pelo controller (ou cron). Criar/editar/excluir: `rollbackFor = Throwable.class`. Leitura: só `readOnly = true` |
| Services chamados | Sem `@Transactional` e nunca salvam. Montam e validam entidades dentro da transação de quem chamou |
| Salvar | Só o método de entrada salva, uma vez por entidade raiz, com `repository.save`. Entidades relacionadas vão pelo cascade do Hibernate |
| Entidades relacionadas | Mapeie os dois lados (`@ManyToOne` + `@JoinColumn` no filho, `@OneToMany(mappedBy)` no pai), carregue a raiz com `left join fetch` ou `@EntityGraph` e trabalhe na coleção em Java. Nada de método de repository só para buscar os filhos de uma entidade já carregada |
| Acesso a banco | Só via `JpaRepository` (query derivada, `@Query` em JPQL, `@Modifying` para update em lote). Sem `JdbcTemplate` nem JDBC puro. Única exceção: stored procedures em `procedures/` |
| Uma entidade por repository | `XRepository` devolve só `X` (`X`, `Optional<X>`, `List<X>`, `Page<X>`, além dos resultados de `exists`/`count`/`@Modifying` sobre `X`). Para obter `Y`, consulte o `YRepository`, mesmo filtrando por um atributo de `X` |
| Paginação | Sempre o `Pageable` do Spring Data na entrada e `Page<T>` na saída: o controller recebe `Pageable`, o repository devolve `Page<Entidade>`, a resposta é `page.map(XxxVO::de)`. Nada de parâmetros `page`/`size` próprios, `LIMIT`/`OFFSET` ou `subList` em memória |
| VOs | `record`s do Java. A conversão é um método estático `de(entidade)` no próprio VO (devolve `null` para `null`), mais `deLista(lista)` para coleções. Sem classes de mapper |
| Erros | Lançar `ResponseStatusException` com **código de mensagem** (`"exemplo.nao.encontrado"`), nunca texto. O advice resolve pelo `mensagens.properties` |
| Comparações | Constante primeiro, com `equals`: `EnumExemplo.VALOR.equals(entidade.getTipo())`, `Boolean.TRUE.equals(...)`, `QUANTIDADE_PADRAO.equals(...)`. Valor `null` dá `false`, não exceção. Nunca `==` entre objetos. Campo de enum no VO é tipado como o enum, então nada de `.name()` |
| Comentários | Só o Javadoc da classe, acima das anotações. Sem `//`, sem Javadoc de método ou campo |
| Log nos controllers | Todo controller tem um logger da própria classe; todo endpoint começa com `log.info("Classe.metodo(args)")`. Interfaces Feign ficam de fora |
| Formatação | Sem linha em branco dentro de função. Sem quebra de linha depois do `=`, em condição de `if`/`while`/`when`, em ternário ou em `?:`. `return` começa a linha. Prefira early return (guard clauses) a `if/else`. Stream só para uma transformação que é devolvida (`filter`/`map`); `for` comum para efeitos colaterais, como adicionar numa lista. Kotlin: sem função de corpo expressão (`fun f() = x`) |
| Idioma | O Javadoc segue o idioma do chat; nomes, logs e códigos de mensagem seguem o idioma do projeto |

As regras completas, com o motivo de cada uma, estão em [`references/package-structure.md`](skills/spring-api-patterns/references/package-structure.md) (em inglês).

### Os exemplos de código

[`skills/spring-api-patterns/examples/`](skills/spring-api-patterns/examples/api/exemplo/) tem uma API de exemplo (`api.exemplo`) com um recurso genérico, `Exemplo`, e um CRUD completo. Ela usa libs compartilhadas fictícias (`lib.exemplo.*`), então não compila sozinha: é uma referência para copiar, não um projeto para rodar.

| Para escrever… | Comece por |
|---|---|
| Classe principal | [`ApiExemploApplication.java`](skills/spring-api-patterns/examples/api/exemplo/ApiExemploApplication.java) |
| Controller (CRUD, paginação, rota pública) | [`controller/ExemploController.java`](skills/spring-api-patterns/examples/api/exemplo/controller/ExemploController.java) |
| Service (transações, validação, códigos de mensagem) | [`service/ExemploService.java`](skills/spring-api-patterns/examples/api/exemplo/service/ExemploService.java) |
| Service chamado por outro service (sem transação, cascade) | [`service/ItemExemploService.java`](skills/spring-api-patterns/examples/api/exemplo/service/ItemExemploService.java) |
| Repository | [`repository/ExemploRepository.java`](skills/spring-api-patterns/examples/api/exemplo/repository/ExemploRepository.java) |
| VO record com `de(entidade)` | [`vo/ExemploVO.java`](skills/spring-api-patterns/examples/api/exemplo/vo/ExemploVO.java), [`vo/ItemExemploVO.java`](skills/spring-api-patterns/examples/api/exemplo/vo/ItemExemploVO.java) |
| Tratamento de exceções | [`advice/RestResponseEntityExceptionHandler.java`](skills/spring-api-patterns/examples/api/exemplo/advice/RestResponseEntityExceptionHandler.java), [`vo/ApiError.java`](skills/spring-api-patterns/examples/api/exemplo/vo/ApiError.java) |
| Configuração | [`config/`](skills/spring-api-patterns/examples/api/exemplo/config/) |
| Job agendado | [`cron/CronExemplo.java`](skills/spring-api-patterns/examples/api/exemplo/cron/CronExemplo.java) |
| Interceptor | [`interceptor/AutenticacaoTokenInterceptor.java`](skills/spring-api-patterns/examples/api/exemplo/interceptor/AutenticacaoTokenInterceptor.java) |
| Stored procedure | [`procedures/ConsultaSituacaoExemploProcedure.java`](skills/spring-api-patterns/examples/api/exemplo/procedures/ConsultaSituacaoExemploProcedure.java) |

Os exemplos usam identificadores em português e Javadoc em inglês. Copie a estrutura; no seu projeto, os nomes seguem o idioma do projeto.
