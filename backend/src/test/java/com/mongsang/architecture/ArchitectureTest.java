package com.mongsang.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

/**
 * backend/CLAUDE.md의 계층 규칙을 코드로 검사한다. 규칙을 어기면 ./mvnw verify가 실패한다.
 *
 * <p>실수로 Controller에서 Mapper를 부르면 리뷰 전에 이 테스트가 먼저 잡아낸다.
 *
 * <p>ArchUnit은 규칙이 검사할 클래스가 하나도 없으면 "규칙이 잘못 쓰였다"고 보고 실패시킨다. 아직 controller, service,
 * mapper 클래스가 없는 개발 초기에도 verify가 통과하도록, 대상이 비어 있을 수 있는 규칙에는 allowEmptyShould(true)를 붙인다.
 */
class ArchitectureTest {

    private static JavaClasses productionClasses;

    @BeforeAll
    static void importClasses() {
        productionClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.mongsang");
    }

    @Test
    @DisplayName("Controller는 Mapper를 직접 사용하지 않는다")
    void controllerDoesNotUseMapper() {
        noClasses()
                .that()
                .resideInAPackage("..controller..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..mapper..")
                .allowEmptyShould(true)
                .check(productionClasses);
    }

    @Test
    @DisplayName("Service와 Mapper는 Controller를 알지 못한다")
    void lowerLayersDoNotDependOnController() {
        noClasses()
                .that()
                .resideInAnyPackage("..service..", "..mapper..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..controller..")
                .allowEmptyShould(true)
                .check(productionClasses);
    }

    @Test
    @DisplayName("Mapper는 Service에 의존하지 않는다")
    void mapperDoesNotDependOnService() {
        noClasses()
                .that()
                .resideInAPackage("..mapper..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..service..")
                .allowEmptyShould(true)
                .check(productionClasses);
    }

    @Test
    @DisplayName("다른 도메인의 Mapper는 직접 쓰지 않고, 그 도메인의 Service를 거친다")
    void mapperIsUsedOnlyInsideItsOwnDomain() {
        for (String domain : List.of("member", "dream", "bubble", "review", "wallet", "auction")) {
            noClasses()
                    .that()
                    .resideOutsideOfPackage("com.mongsang." + domain + "..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("com.mongsang." + domain + ".mapper..")
                    .allowEmptyShould(true)
                    .check(productionClasses);
        }
    }

    @Test
    @DisplayName("@Transactional은 Service 계층에만 붙인다")
    void transactionalOnlyInService() {
        noClasses()
                .that()
                .resideOutsideOfPackage("..service..")
                .should()
                .beAnnotatedWith(Transactional.class)
                .check(productionClasses);
        noMethods()
                .that()
                .areDeclaredInClassesThat()
                .resideOutsideOfPackage("..service..")
                .should()
                .beAnnotatedWith(Transactional.class)
                .check(productionClasses);
    }

    @Test
    @DisplayName("Controller는 controller 패키지에 두고 이름이 Controller로 끝난다")
    void controllerNaming() {
        classes()
                .that()
                .areAnnotatedWith(RestController.class)
                .should()
                .resideInAPackage("..controller..")
                .andShould()
                .haveSimpleNameEndingWith("Controller")
                .allowEmptyShould(true)
                .check(productionClasses);
    }

    @Test
    @DisplayName("Mapper 인터페이스는 mapper 패키지에 두고 이름이 Mapper로 끝난다")
    void mapperNaming() {
        classes()
                .that()
                .areAnnotatedWith(org.apache.ibatis.annotations.Mapper.class)
                .should()
                .resideInAPackage("..mapper..")
                .andShould()
                .haveSimpleNameEndingWith("Mapper")
                .allowEmptyShould(true)
                .check(productionClasses);
    }

    @Test
    @DisplayName("System.out, System.err, printStackTrace를 쓰지 않는다 (로거 사용)")
    void noStandardStreams() {
        NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS.check(productionClasses);
        NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING.check(productionClasses);
    }

    @Test
    @DisplayName("프로젝트 안에 이름이 같은 클래스가 두 개 이상 없다")
    void classNamesAreUnique() {
        Map<String, List<String>> duplicated = productionClasses.stream()
                .filter(javaClass -> !javaClass.isNestedClass() && !javaClass.isAnonymousClass())
                .collect(Collectors.groupingBy(
                        JavaClass::getSimpleName, Collectors.mapping(JavaClass::getName, Collectors.toList())))
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue().size() > 1)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        assertThat(duplicated).as("중복된 클래스 이름").isEmpty();
    }
}
