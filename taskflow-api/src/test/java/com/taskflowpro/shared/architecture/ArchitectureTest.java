package com.taskflowpro.shared.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

@DisplayName("Testes de Arquitetura — Clean Architecture")
class ArchitectureTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importarClasses() {
        classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.taskflowpro");
    }

    @Test
    @DisplayName("Camadas da Clean Architecture devem respeitar dependências unidirecionais")
    void arquiteturaEmCamadasDeveSerRespeitada() {
        ArchRule regra = layeredArchitecture()
            .consideringAllDependencies()
            .optionalLayer("Presentation").definedBy("..presentation..")
            .optionalLayer("Application").definedBy("..application..")
            .optionalLayer("Domain").definedBy("..domain..")
            .optionalLayer("Infrastructure").definedBy("..infrastructure..")
            .whereLayer("Presentation").mayOnlyAccessLayers("Application")
            .whereLayer("Application").mayOnlyAccessLayers("Domain")
            .whereLayer("Infrastructure").mayOnlyAccessLayers("Domain", "Application")
            .whereLayer("Domain").mayNotAccessAnyLayer();

        regra.check(classes);
    }

    @Test
    @DisplayName("Repositórios não devem ser acessados diretamente por controllers")
    void repositoriosNaoDevemSerAcessadosPorControllers() {
        ArchRule regra = noClasses()
            .that().resideInAPackage("..presentation..")
            .should().accessClassesThat()
            .resideInAPackage("..infrastructure.persistence..")
            .allowEmptyShould(true);

        regra.check(classes);
    }

    @Test
    @DisplayName("Entidades de domínio não devem depender de Spring")
    void dominioNaoDeveDependerDeSpring() {
        ArchRule regra = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat()
            .resideInAPackage("org.springframework..")
            .allowEmptyShould(true);

        regra.check(classes);
    }

    @Test
    @DisplayName("Services devem ser anotados com @Service")
    void serviceDevemSerAnotados() {
        ArchRule regra = classes()
            .that().resideInAPackage("..application.service..")
            .and().haveSimpleNameEndingWith("Service")
            .should().beAnnotatedWith(org.springframework.stereotype.Service.class)
            .allowEmptyShould(true);

        regra.check(classes);
    }

    @Test
    @DisplayName("Controllers devem residir no pacote presentation")
    void controllersDevemEstarNaPresentationLayer() {
        ArchRule regra = classes()
            .that().areAnnotatedWith(
                org.springframework.web.bind.annotation.RestController.class)
            .should().resideInAPackage("..presentation..")
            .allowEmptyShould(true);

        regra.check(classes);
    }
}
