# Common Java Modules

[![Build status](https://github.com/navikt/common-java-modules/actions/workflows/main.yml/badge.svg)](https://github.com/navikt/common-java-modules/actions/workflows/main.yml)

Felles Java moduler som løser vanlige problemer som f.eks. Kafka, token exchange, logging, observability etc...

Hver av modulene er laget for å løse et spesifikt behov og man kan plukke og mikse de modulene man trenger etter behov.

## Hvordan ta i bruk

Modulene blir publisert til GitHub Package Registry. For at maven/gradle skal hente modulene fra riktig sted så må følgende settes opp.

Maven:
```xml
    <repositories>
        <!-- Legger til central eksplisitt for prioritet over github -->
        <repository>
            <id>central</id>
            <url>https://repo.maven.apache.org/maven2</url>
        </repository>
        <repository>
            <id>github</id>
            <url>https://github-package-registry-mirror.gc.nav.no/cached/maven-release</url>
        </repository>
    </repositories>
```

Gradle:
```groovy
repositories {
    // Legger til central eksplisitt for prioritet over github
    mavenCentral()
    maven { url "https://github-package-registry-mirror.gc.nav.no/cached/maven-release" }
}
```

Etter dette er gjort kan man legge til de modulene som man trenger, eksemplet nedenfor viser hvordan man trekker inn **token-client**-modulen:
For å finne siste release versjon av common-java-modules, se https://github.com/navikt/common-java-modules/releases.
Versjonene er på følgende format: `4.YYYY.MM.DD_HH.mm-<12-tegns SHA>` (med `-beta` for betaversjoner).

Maven:
```xml
<dependency>
    <groupId>no.nav.common</groupId>
    <artifactId>token-client</artifactId>
    <version>INSERT_LATEST_VERSION</version>
</dependency>
```

Gradle:
```groovy
dependencies {
    implementation 'no.nav.common:token-client:INSERT_LATEST_VERSION'
}
```

## Modules

### Audit log
Audit logging on NAIS. Contains code and logback config to make it easy to write audit logs.

[Read more here](audit-log/README.md)

### Kafka
High-level abstractions built on-top of `org.apache.kafka.kafka-clients` to prevent common mistakes when dealing with Kafka.

[Read more here](kafka/README.md)

### Token client
OAuth2 token clients which can be used with Azure AD and TokenX for machine-to-machine and on-behalf-of flows when sending requests between applications. 
Provides easy-to-use clients which requires minimal configuration for applications running on NAIS.

For TokenX token exchange through Texas in Nais, see
[Texas token exchange](token-client/README.md#exchanging-tokenx-on-behalf-of-token).

[Read more here](token-client/README.md)

## Versions and compatibility

The active development branch is `main`, and current releases use the `4.` prefix.
The build publishes 19 framework-agnostic library modules. Version 1 included
`api-app`; version 2 removed that coupling. Those versions describe historical
APIs, not the current branch layout.

New releases no longer publish `abac` or `mor-pom`. Previously published
versions remain available.

The dependency scope cleanup preserves existing API exports between common
modules. Internal third-party dependencies use `implementation` or `runtimeOnly`
where their types are not part of the public API. Runtime dependencies remain
available; dependency versions and optional/provided contracts are unchanged.
See [the dependency scope policy](build-logic/README.md#valg-av-dependency-scope)
for the distinction between API, implementation, runtime, and optional dependencies.

### Removed legacy authentication APIs

New releases no longer include the deprecated `Javax*` authentication helpers in
`auth` and `test`. Use their counterparts without the `Javax` prefix.
The legacy STS classes `AzureAdScopedTokenProvider`, `AzureAdServiceTokenProvider`,
`MsGraphTokenProvider`, `AzureAdServiceTokenProviderBuilder`, and
`sts.utils.AzureAdEnvironmentVariables` have also been removed. Use
[`token-client`](token-client/README.md) for Azure AD tokens and environment constants.
The OpenAM classes `OpenAmSystemUserTokenProvider` and `OpenAmUtils` are removed too.

These removals break source and binary compatibility for callers of those APIs.
Consumers that cannot migrate must pin an older published version.
Existing published versions remain available. Oracle repositories, CXF integration,
and `NaisSystemUserTokenProvider` are retained.

### Removed legacy PDL constructors

The three deprecated `PdlClientImpl` constructors without `behandlingsnummer`
have been removed. Pass the treatment number explicitly to a remaining constructor.
This breaks source and binary compatibility for callers of the removed constructors.
Consumers that cannot migrate must pin an older published version.

### Remaining SSL compatibility cleanup

The `test` module still includes deprecated SSL compatibility APIs. Candidates
for removal are `SSLTestUtils.disableCertificateChecks()`,
`SSLTestUtils.setupKeyAndTrustStore()`, and `CertificateCheckDisabler`, which
reject global TLS changes, plus the `TRUST_ALL_SSL_SOCKET_FACTORY` and
`ALLOW_ALL_HOSTNAME_VERIFIER` aliases in `SSLTestUtils`.

`TrustAllSSLSocketFactory` and `CxfCertificateValidationDisabler` have misleading
names but are still used internally. Replacing them must preserve certificate
and hostname validation, including the CXF XML configuration and tests.
These APIs have not been removed. Future removals will break source and binary
compatibility for their callers.

## Checking for new dependency versions

```shell
./gradlew dependencyUpdates
```

## Code formatting

Spotless runs Palantir Java Format for Java and ktlint for Kotlin and Gradle
Kotlin DSL files. Run from the repository root:

```shell
./gradlew spotlessCheck
./gradlew spotlessApply
```

`spotlessCheck` reports formatting differences without changing source files.
`spotlessApply` formats all targeted files, including main/test Java sources,
the Kotlin sources in `build-logic`, and Gradle Kotlin DSL scripts.
Kotlin formatting uses the root `.editorconfig`.
Formatter versions follow the pinned Spotless plugin version.
Java wildcard imports, including static wildcard imports, fail the formatting
check. Use explicit imports. The root `.editorconfig` also configures IntelliJ
to prefer explicit Java imports.

`spotlessCheck` runs automatically as part of `check` and `build`. Formatting
violations fail the build. Run `./gradlew spotlessApply` and commit the formatting
changes before pushing.

## Building the libraries

Use JDK 21 and the checked-in Gradle wrapper. Docker must be running for
the Kafka/PostgreSQL integration tests. Run from the root directory:

```shell
./gradlew clean build
```

For the local Maven repository equivalent of the old `mvn clean install`,
run `./gradlew clean build publishToMavenLocal`. This is not needed for
normal builds and must not be used when publication is prohibited.

Other useful commands:

```shell
# Build all main/test/source archives and publication POMs, without publishing.
./gradlew publicationArtifacts

# Equivalent of the optional Maven coverage profile.
./gradlew -Pcoverage check jacocoTestReport

# Equivalent of the optional Maven release/Javadoc profile.
./gradlew -Prelease publicationArtifacts
```

Unqualified task names run matching tasks in the root project and all modules.
An explicit path such as `:check` runs only the root task; the root project
has no `:publish` task.

Coordinates remain `no.nav.common:<module>`. The default development version
is `1-SNAPSHOT`; override it with `-Prevision=<version>`. Existing Maven consumer
examples above remain valid.

Maven-compatibility and `mor-pom` retirement details are documented in this
repository's build-logic and module READMEs.

### Contact

For questions, create an issue on the Github repository.

See the [CODEOWNERS file](CODEOWNERS) for information on who to contact.
