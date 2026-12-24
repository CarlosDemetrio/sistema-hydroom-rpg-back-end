package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.SiglaEmUsoResponse;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.aot.hint.TypeReference;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.util.ClassUtils;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;


public class NativeHintsRegistrar implements RuntimeHintsRegistrar {

    /**
     * Tudo o que o Spring Session grava no banco (serialização Java): contexto, token, usuário,
     * autoridades, pedido salvo e a exceção de um login recusado. A lista é conferida por
     * {@code SessaoNativaHintsTest}.
     */
    private static final String[] NA_SESSAO = {
            "[B",
            "[Ljava.lang.StackTraceElement;",
            "[Ljava.lang.String;",
            "java.lang.Enum",
            "java.lang.Exception",
            "java.lang.RuntimeException",
            "java.lang.StackTraceElement",
            "java.lang.String$CaseInsensitiveComparator",
            "java.lang.Throwable",
            "java.time.Ser",
            "java.util.ArrayList",
            "java.util.Collections$EmptyList",
            "java.util.Collections$EmptyMap",
            "java.util.Collections$UnmodifiableCollection",
            "java.util.Collections$UnmodifiableList",
            "java.util.Collections$UnmodifiableMap",
            "java.util.Collections$UnmodifiableSet",
            "java.util.HashMap",
            "java.util.HashSet",
            "java.util.LinkedHashMap",
            "java.util.LinkedHashSet",
            "java.util.Locale",
            "java.util.TreeMap",
            "org.springframework.core.NestedRuntimeException",
            "org.springframework.http.HttpHeaders",
            "org.springframework.http.HttpStatus",
            "org.springframework.http.ReadOnlyHttpHeaders",
            "org.springframework.security.authentication.AbstractAuthenticationToken",
            "org.springframework.security.core.AuthenticationException",
            "org.springframework.security.core.authority.FactorGrantedAuthority",
            "org.springframework.security.core.authority.SimpleGrantedAuthority",
            "org.springframework.security.core.context.SecurityContextImpl",
            "org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken",
            "org.springframework.security.oauth2.client.authentication.OAuth2LoginAuthenticationToken",
            "org.springframework.security.oauth2.client.registration.ClientRegistration",
            "org.springframework.security.oauth2.client.registration.ClientRegistration$ClientSettings",
            "org.springframework.security.oauth2.client.registration.ClientRegistration$ProviderDetails",
            "org.springframework.security.oauth2.client.registration.ClientRegistration$ProviderDetails$UserInfoEndpoint",
            "org.springframework.security.oauth2.core.AuthenticationMethod",
            "org.springframework.security.oauth2.core.AuthorizationGrantType",
            "org.springframework.security.oauth2.core.ClientAuthenticationMethod",
            "org.springframework.security.oauth2.core.OAuth2AuthenticationException",
            "org.springframework.security.oauth2.core.OAuth2AuthorizationException",
            "org.springframework.security.oauth2.core.OAuth2Error",
            "org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange",
            "org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest",
            "org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponse",
            "org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponseType",
            "org.springframework.security.oauth2.core.user.DefaultOAuth2User",
            "org.springframework.security.oauth2.core.user.OAuth2UserAuthority",
            "org.springframework.security.web.authentication.WebAuthenticationDetails",
            "org.springframework.security.web.savedrequest.DefaultSavedRequest",
            "org.springframework.security.web.savedrequest.SavedCookie",
            "org.springframework.util.LinkedCaseInsensitiveMap",
            "org.springframework.util.LinkedCaseInsensitiveMap$1",
            "org.springframework.util.MultiValueMapAdapter",
            "org.springframework.web.client.HttpServerErrorException",
            "org.springframework.web.client.HttpServerErrorException$InternalServerError",
            "org.springframework.web.client.HttpStatusCodeException",
            "org.springframework.web.client.RestClientException",
            "org.springframework.web.client.RestClientResponseException"
    };

    /** Só aparecem em falhas de rede ou respostas do Google que o teste não provoca. */
    private static final String[] NA_SESSAO_SE_O_GOOGLE_FALHAR = {
            "java.io.IOException",
            "java.io.InterruptedIOException",
            "java.lang.Boolean",
            "java.lang.Integer",
            "java.lang.Long",
            "java.lang.Number",
            "java.lang.String",
            "java.net.ConnectException",
            "java.net.SocketException",
            "java.net.SocketTimeoutException",
            "java.net.URL",
            "java.net.UnknownHostException",
            "java.time.Instant",
            "java.util.CollSer",
            "java.util.Date",
            "javax.net.ssl.SSLException",
            "javax.net.ssl.SSLHandshakeException",
            "org.springframework.web.client.HttpClientErrorException",
            "org.springframework.web.client.HttpClientErrorException$BadRequest",
            "org.springframework.web.client.HttpClientErrorException$Forbidden",
            "org.springframework.web.client.HttpClientErrorException$TooManyRequests",
            "org.springframework.web.client.HttpClientErrorException$Unauthorized",
            "org.springframework.web.client.HttpServerErrorException$BadGateway",
            "org.springframework.web.client.HttpServerErrorException$GatewayTimeout",
            "org.springframework.web.client.HttpServerErrorException$ServiceUnavailable",
            "org.springframework.web.client.ResourceAccessException",
            "org.springframework.web.client.UnknownContentTypeException"
    };
    @Override
    public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
        registrarSerializacao(hints, classLoader, NA_SESSAO);
        registrarSerializacao(hints, classLoader, NA_SESSAO_SE_O_GOOGLE_FALHAR);
        registrarSerializacao(hints, classLoader, familiasDeColecoes());
        registrarUsoPorReflexao(hints, classLoader);
        registrarDtos(hints, classLoader);

        // Hibernate 7 strategy classes: AOT-generated reflect-config references
        // MetadataBuildingOptionsImpl$1 and $2 which no longer exist in Hibernate 7.x,
        // so the conditional registrations are never triggered. Register unconditionally.
        hints.reflection().registerType(
            org.hibernate.boot.model.relational.ColumnOrderingStrategyStandard.class,
            MemberCategory.INVOKE_DECLARED_CONSTRUCTORS
        );
        hints.reflection().registerType(
            org.hibernate.boot.model.relational.ColumnOrderingStrategyLegacy.class,
            MemberCategory.INVOKE_DECLARED_CONSTRUCTORS
        );
        hints.reflection().registerType(
            org.hibernate.boot.model.naming.ImplicitNamingStrategyJpaCompliantImpl.class,
            MemberCategory.INVOKE_DECLARED_CONSTRUCTORS
        );
        hints.reflection().registerType(
            org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl.class,
            MemberCategory.INVOKE_DECLARED_CONSTRUCTORS
        );

        // Hibernate 7 moved PostgreSQL JDBC types to org.hibernate.dialect.type package.
        // AOT-generated config still references old org.hibernate.dialect.PostgreSQL* names,
        // causing ClassNotFoundException in PgJdbcHelper.createJdbcType() via Class.forName().
        registerPostgreSQLDialectTypes(hints);

        // exp4j: uses reflection to parse mathematical expressions
        hints.reflection().registerType(
            net.objecthunter.exp4j.Expression.class,
            MemberCategory.values()
        );
        hints.reflection().registerType(
            net.objecthunter.exp4j.ExpressionBuilder.class,
            MemberCategory.values()
        );

        // Cloudinary: loads HTTP strategies via Class.forName() at runtime
        hints.reflection().registerType(
            com.cloudinary.http5.UploaderStrategy.class,
            MemberCategory.values()
        );
        hints.reflection().registerType(
            com.cloudinary.http5.ApiStrategy.class,
            MemberCategory.values()
        );
        hints.reflection().registerType(
            com.cloudinary.Cloudinary.class,
            MemberCategory.values()
        );
        hints.reflection().registerType(
            com.cloudinary.Configuration.class,
            MemberCategory.values()
        );

        // Hibernate 7 annotation model: all *Annotation classes in this package are
        // instantiated via reflection using constructor(ModelsContext) at startup.
        // There are ~277 classes — scan dynamically to avoid listing them all manually.
        registerHibernateAnnotationModelClasses(hints, classLoader);

        // DialectOverridesAnnotationHelper.buildOverrideMap() calls
        // DialectOverride.class.getDeclaredClasses() to build annotation → override mapping.
        // Without this, any entity with @SQLRestriction/@SQLInsert etc. fails at startup.
        registerDialectOverrideClasses(hints);
    }

    private void registerHibernateAnnotationModelClasses(RuntimeHints hints, ClassLoader classLoader) {
        // Include abstract classes too, since isCandidateComponent normally skips them
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false) {
                    @Override
                    protected boolean isCandidateComponent(AnnotatedBeanDefinition beanDefinition) {
                        return true;
                    }
                };
        scanner.addIncludeFilter((metadataReader, factory) -> true);

        for (BeanDefinition bd : scanner.findCandidateComponents(
                "org.hibernate.boot.models.annotations.internal")) {
            try {
                Class<?> clazz = Class.forName(bd.getBeanClassName(), false, classLoader);
                hints.reflection().registerType(clazz,
                        MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                        MemberCategory.DECLARED_FIELDS);
            } catch (ClassNotFoundException | NoClassDefFoundError ignored) {}
        }
    }

    private void registerDialectOverrideClasses(RuntimeHints hints) {
        MemberCategory[] all = MemberCategory.values();
        // DialectOverridesAnnotationHelper.buildOverrideMap() scans DialectOverride.class.getDeclaredClasses()
        // to build its annotation → override map. GraalVM removes unreachable classes, so the inner
        // annotation types (DialectOverride$SQLInsert, $SQLRestriction, etc.) disappear from the native
        // image if not registered, making getDeclaredClasses() return an incomplete array and
        // causing "Specified Annotation type does not have an override form" at startup.
        hints.reflection().registerType(org.hibernate.annotations.DialectOverride.class, all);
        for (Class<?> inner : org.hibernate.annotations.DialectOverride.class.getDeclaredClasses()) {
            hints.reflection().registerType(inner, all);
        }
        hints.reflection().registerType(org.hibernate.boot.models.DialectOverrideAnnotations.class, all);
    }

    private void registerPostgreSQLDialectTypes(RuntimeHints hints) {
        // PgJdbcHelper.createJdbcType() uses Class.forName() to load these types at runtime.
        // Hibernate 7 moved them from org.hibernate.dialect to org.hibernate.dialect.type,
        // but the AOT config still has the old (Hibernate 6) package names.
        MemberCategory[] all = MemberCategory.values();
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLInetJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLCastingInetJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLIntervalSecondJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLCastingIntervalSecondJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLStructPGObjectJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLStructCastingJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLJsonPGObjectJsonType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLJsonPGObjectJsonbType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLCastingJsonJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLArrayJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLArrayJdbcTypeConstructor.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLCastingJsonArrayJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLCastingJsonArrayJdbcTypeConstructor.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLJsonArrayPGObjectType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLJsonArrayPGObjectJsonJdbcTypeConstructor.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLJsonArrayPGObjectJsonbJdbcTypeConstructor.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLEnumJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLOrdinalEnumJdbcType.class, all);
        hints.reflection().registerType(org.hibernate.dialect.type.PostgreSQLUUIDJdbcType.class, all);
    }
    /** Registro pelo nome: há classe anônima na sessão, que o registro por {@code Class} não aceita. */
    private void registrarSerializacao(RuntimeHints hints, ClassLoader classLoader, String[] nomes) {
        for (String nome : nomes) {
            if (!ClassUtils.isPresent(nome, classLoader)) {
                throw new IllegalStateException("Classe da sessão sumiu, atualize a lista: " + nome);
            }
            TypeReference referencia = nome.startsWith("[")
                    ? TypeReference.of(ClassUtils.resolveClassName(nome, classLoader))
                    : TypeReference.of(nome);
            hints.reflection().registerType(referencia, tipo -> tipo.withJavaSerialization(true));
        }
    }

    /**
     * Todas as coleções prontas do Java: a classe usada muda com o tamanho e o tipo da lista
     * ({@code List.of} de um ou de três elementos, lista vazia, lista só de leitura), e as que trocam
     * a si mesmas na gravação ({@code writeReplace}) não aparecem nos bytes.
     */
    private String[] familiasDeColecoes() {
        List<String> nomes = new ArrayList<>(List.of("java.util.CollSer"));
        acrescentarInternas(nomes, Collections.class, "Unmodifiable", "Synchronized", "Empty", "Singleton",
                "Checked", "SetFromMap", "ReverseComparator");
        try {
            acrescentarInternas(nomes, Class.forName("java.util.ImmutableCollections"), "");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
        return nomes.toArray(String[]::new);
    }

    private void acrescentarInternas(List<String> nomes, Class<?> dona, String... prefixos) {
        for (Class<?> interna : dona.getDeclaredClasses()) {
            if (Serializable.class.isAssignableFrom(interna) && !interna.isInterface()
                    && Arrays.stream(prefixos).anyMatch(interna.getSimpleName()::startsWith)) {
                nomes.add(interna.getName());
            }
        }
    }

    /**
     * Todo DTO e o vetor dele: listas viram vetor na conversão, e a exportação lê os componentes dos
     * registros por reflexão. Por varredura, para um DTO novo não depender de alguém lembrar.
     */
    private void registrarDtos(RuntimeHints hints, ClassLoader classLoader) {
        for (Class<?> dto : classesDe("br.com.hydroom.rpg.fichacontrolador.dto", classLoader)) {
            hints.reflection().registerType(dto,
                    MemberCategory.INVOKE_PUBLIC_METHODS,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS);
            hints.reflection().registerType(dto.arrayType());
        }
    }

    /** As classes do pacote, inclusive as internas, abstratas e interfaces. */
    private List<Class<?>> classesDe(String pacote, ClassLoader classLoader) {
        ClassPathScanningCandidateComponentProvider busca =
                new ClassPathScanningCandidateComponentProvider(false) {
                    @Override
                    protected boolean isCandidateComponent(AnnotatedBeanDefinition beanDefinition) {
                        return true;
                    }
                };
        busca.addIncludeFilter((metadataReader, factory) -> true);
        List<Class<?>> classes = new ArrayList<>();
        for (BeanDefinition bd : busca.findCandidateComponents(pacote)) {
            try {
                classes.add(Class.forName(bd.getBeanClassName(), false, classLoader));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        return classes;
    }

    /** O que o código chama por reflexão e a análise da compilação nativa não vê. */
    private void registrarUsoPorReflexao(RuntimeHints hints, ClassLoader classLoader) {
        // @PreAuthorize("@authz...") é SpEL: o método é achado pelo nome em tempo de execução
        hints.reflection().registerType(AuthorizationService.class, MemberCategory.INVOKE_PUBLIC_METHODS);
        // "select new" em consulta JPQL
        hints.reflection().registerType(SiglaEmUsoResponse.class, MemberCategory.INVOKE_PUBLIC_CONSTRUCTORS);

        // BeanUtils copia propriedades das entidades (recadastro de nome excluído, importação)
        for (Class<?> entidade : classesDe("br.com.hydroom.rpg.fichacontrolador.model", classLoader)) {
            hints.reflection().registerType(entidade,
                    MemberCategory.INVOKE_PUBLIC_METHODS,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS);
            hints.reflection().registerType(entidade.arrayType());
        }
    }
}
