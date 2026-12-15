package com.photographynow;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Reglas de la arquitectura hexagonal. Si alguien las rompe, la compilación de tests falla.
 *
 * Estructura esperada por contexto (identity, corrections, learning...):
 * <pre>
 *   &lt;contexto&gt;.domain                          Java puro: entidades, objetos de valor, reglas
 *   &lt;contexto&gt;.application.port.in            casos de uso (interfaces que llaman los adaptadores de entrada)
 *   &lt;contexto&gt;.application.port.out           lo que la aplicación necesita del exterior (interfaces)
 *   &lt;contexto&gt;.application.service            implementa port.in usando port.out
 *   &lt;contexto&gt;.infrastructure.adapter.in.*     controladores REST, listeners...
 *   &lt;contexto&gt;.infrastructure.adapter.out.*    JPA, almacenamiento de fotos, pagos...
 * </pre>
 *
 * Una regla que no encuentre ninguna clase falla: así no puede quedar vacía sin que nadie se entere.
 */
@AnalyzeClasses(packages = "com.photographynow", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    // --- El dominio no sabe nada del resto -------------------------------------------------

    @ArchTest
    static final ArchRule domain_does_not_depend_on_outer_layers =
            noClasses().that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage("..application..", "..infrastructure..");

    @ArchTest
    static final ArchRule domain_is_framework_free =
            noClasses().that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework..", "jakarta.persistence..", "jakarta.validation..",
                            "com.fasterxml.jackson..", "tools.jackson..", "org.hibernate..");

    // --- La aplicación depende del dominio y de sus propios puertos, nunca de adaptadores -----

    @ArchTest
    static final ArchRule application_does_not_depend_on_infrastructure =
            noClasses().that().resideInAPackage("..application..")
                    .should().dependOnClassesThat().resideInAPackage("..infrastructure..");

    @ArchTest
    static final ArchRule application_does_not_know_web_or_persistence_frameworks =
            noClasses().that().resideInAPackage("..application..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework.web..", "org.springframework.http..",
                            "org.springframework.data..", "jakarta.persistence..", "org.hibernate..");

    // --- Los puertos son contratos: solo interfaces ------------------------------------------

    @ArchTest
    static final ArchRule ports_are_interfaces =
            classes().that().resideInAnyPackage("..application.port.in..", "..application.port.out..")
                    .and().areTopLevelClasses()          // los records de órdenes anidados dentro del puerto no cuentan
                    .should().beInterfaces();

    // --- Los adaptadores no se conocen entre sí (se comunican a través de la aplicación) -----

    @ArchTest
    static final ArchRule inbound_adapters_do_not_use_outbound_adapters =
            noClasses().that().resideInAPackage("..infrastructure.adapter.in..")
                    .should().dependOnClassesThat().resideInAPackage("..infrastructure.adapter.out..");

    @ArchTest
    static final ArchRule outbound_adapters_do_not_use_inbound_adapters =
            noClasses().that().resideInAPackage("..infrastructure.adapter.out..")
                    .should().dependOnClassesThat().resideInAPackage("..infrastructure.adapter.in..");

    // --- Los contextos no se conocen entre sí: solo comparten lo que haya en "shared" ----------

    @ArchTest
    static final ArchRule photos_does_not_depend_on_identity =
            noClasses().that().resideInAPackage("com.photographynow.photos..")
                    .should().dependOnClassesThat().resideInAPackage("com.photographynow.identity..");

    @ArchTest
    static final ArchRule identity_does_not_depend_on_photos =
            noClasses().that().resideInAPackage("com.photographynow.identity..")
                    .should().dependOnClassesThat().resideInAPackage("com.photographynow.photos..");

    @ArchTest
    static final ArchRule corrections_does_not_depend_on_identity =
            noClasses().that().resideInAPackage("com.photographynow.corrections..")
                    .should().dependOnClassesThat().resideInAPackage("com.photographynow.identity..");

    @ArchTest
    static final ArchRule nobody_depends_on_corrections =
            noClasses().that().resideInAnyPackage("com.photographynow.identity..", "com.photographynow.photos..", "com.photographynow.chat..")
                    .should().dependOnClassesThat().resideInAPackage("com.photographynow.corrections..");

    /** El chat no sabe nada de correcciones: es el que las usa a él, no al revés. */
    @ArchTest
    static final ArchRule chat_never_touches_corrections =
            noClasses().that().resideInAPackage("com.photographynow.chat..")
                    .should().dependOnClassesThat().resideInAPackage("com.photographynow.corrections..");

    /** Las fotos adjuntas a los mensajes se tocan desde un único adaptador, {@code adapter.out.photos}... */
    @ArchTest
    static final ArchRule chat_reaches_photos_only_through_its_photos_adapter =
            noClasses().that().resideInAPackage("com.photographynow.chat..")
                    .and().resideOutsideOfPackage("..adapter.out.photos..")
                    .should().dependOnClassesThat().resideInAPackage("com.photographynow.photos..");

    /** ...y allí, solo con el puerto público de consulta de fotos, no con sus servicios ni su infraestructura. */
    @ArchTest
    static final ArchRule chat_uses_only_the_public_photos_api =
            noClasses().that().resideInAPackage("com.photographynow.chat..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.photographynow.photos.infrastructure..",
                            "com.photographynow.photos.application.service..",
                            "com.photographynow.photos.application.port.out..");

    /** Del contexto de identidad solo necesita saber si alguien existe y si es del equipo: un único adaptador... */
    @ArchTest
    static final ArchRule chat_reaches_identity_only_through_its_directory_adapter =
            noClasses().that().resideInAPackage("com.photographynow.chat..")
                    .and().resideOutsideOfPackage("..adapter.out.directory..")
                    .should().dependOnClassesThat().resideInAPackage("com.photographynow.identity..");

    /** ...y allí, solo con la consulta pública (que no expone correos ni roles concretos), no con su dominio ni sus servicios. */
    @ArchTest
    static final ArchRule chat_uses_only_the_public_identity_api =
            noClasses().that().resideInAPackage("com.photographynow.chat..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.photographynow.identity.domain..",
                            "com.photographynow.identity.infrastructure..",
                            "com.photographynow.identity.application.service..",
                            "com.photographynow.identity.application.port.out..");

    @ArchTest
    static final ArchRule identity_and_photos_do_not_depend_on_chat =
            noClasses().that().resideInAnyPackage("com.photographynow.identity..", "com.photographynow.photos..")
                    .should().dependOnClassesThat().resideInAPackage("com.photographynow.chat..");

    /** Correcciones solo toca el chat desde su adaptador de salida {@code adapter.out.chat}... */
    @ArchTest
    static final ArchRule corrections_reaches_chat_only_through_its_chat_adapter =
            noClasses().that().resideInAPackage("com.photographynow.corrections..")
                    .and().resideOutsideOfPackage("..adapter.out.chat..")
                    .should().dependOnClassesThat().resideInAPackage("com.photographynow.chat..");

    /** ...y allí, solo con el puerto público de entrada del chat. */
    @ArchTest
    static final ArchRule corrections_uses_only_the_public_chat_api =
            noClasses().that().resideInAPackage("com.photographynow.corrections..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.photographynow.chat.infrastructure..",
                            "com.photographynow.chat.application.service..",
                            "com.photographynow.chat.application.port.out..");

    /** Correcciones solo toca fotos en un sitio: su adaptador de salida {@code adapter.out.photos}. */
    @ArchTest
    static final ArchRule corrections_reaches_photos_only_through_its_photos_adapter =
            noClasses().that().resideInAPackage("com.photographynow.corrections..")
                    .and().resideOutsideOfPackage("..adapter.out.photos..")
                    .should().dependOnClassesThat().resideInAPackage("com.photographynow.photos..");

    /** ...y allí, solo con la parte pública de fotos: el puerto de consulta, no sus servicios ni su infraestructura. */
    @ArchTest
    static final ArchRule corrections_uses_only_the_public_photos_api =
            noClasses().that().resideInAPackage("com.photographynow.corrections..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.photographynow.photos.infrastructure..",
                            "com.photographynow.photos.application.service..",
                            "com.photographynow.photos.application.port.out..");

    // --- Reglas generales entre TODOS los contextos (incluidos los más recientes) ---------------

    private static final List<String> CONTEXTS = List.of("identity", "photos", "corrections", "chat", "plans", "lessons",
            "challenges", "references", "progress", "bookings", "payments", "notifications");

    /** Un contexto solo toca a otro desde un adaptador de salida ({@code adapter.out}): nunca desde su dominio ni sus casos de uso. */
    @ArchTest
    static void contexts_reach_each_other_only_from_outbound_adapters(JavaClasses classes) {
        for (String context : CONTEXTS) {
            for (String other : CONTEXTS) {
                if (context.equals(other)) {
                    continue;
                }
                noClasses().that().resideInAPackage("com.photographynow." + context + "..")
                        .and().resideOutsideOfPackage("..adapter.out..")
                        .should().dependOnClassesThat().resideInAPackage("com.photographynow." + other + "..")
                        .because(context + " no puede depender de " + other + " fuera de un adaptador de salida")
                        .check(classes);
            }
        }
    }

    /** ...y aun así, solo de la parte pública del otro (sus puertos de entrada), nunca de su infraestructura ni de sus servicios. */
    @ArchTest
    static void contexts_use_only_the_public_ports_of_the_others(JavaClasses classes) {
        for (String context : CONTEXTS) {
            for (String other : CONTEXTS) {
                if (context.equals(other)) {
                    continue;
                }
                noClasses().that().resideInAPackage("com.photographynow." + context + "..")
                        .should().dependOnClassesThat().resideInAnyPackage(
                                "com.photographynow." + other + ".infrastructure..",
                                "com.photographynow." + other + ".application.service..",
                                "com.photographynow." + other + ".application.port.out..")
                        .because(context + " solo puede usar los puertos públicos de " + other)
                        .check(classes);
            }
        }
    }

    /** Los contextos "base" no saben nada de los que se apoyan en ellos. */
    @ArchTest
    static final ArchRule base_contexts_do_not_depend_on_the_features_built_on_them =
            noClasses().that().resideInAnyPackage("com.photographynow.identity..", "com.photographynow.photos..",
                            "com.photographynow.notifications..", "com.photographynow.plans..")
                    .should().dependOnClassesThat().resideInAnyPackage("com.photographynow.corrections..", "com.photographynow.chat..",
                            "com.photographynow.lessons..", "com.photographynow.challenges..", "com.photographynow.references..",
                            "com.photographynow.progress..", "com.photographynow.bookings..", "com.photographynow.payments..");

    // --- Los datos de prueba con claves conocidas jamás pueden llegar a producción ---------------

    @ArchTest
    static final ArchRule seeders_exist_only_under_a_profile =
            classes().that().haveSimpleNameEndingWith("Seeder")
                    .should().beAnnotatedWith(org.springframework.context.annotation.Profile.class);

    // --- Inversión de dependencias: todo se inyecta por constructor --------------------------

    @ArchTest
    static final ArchRule no_field_injection =
            fields().should().notBeAnnotatedWith("org.springframework.beans.factory.annotation.Autowired");
}
