package com.mongsang.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Mapper XML이 팀 규칙을 지키는지 검사한다. */
class MapperXmlRuleTest {

    private static final Path MAPPER_DIR = Path.of("src/main/resources/mapper");

    @Test
    @DisplayName("Mapper XML에서 ${} 치환을 쓰지 않는다 (SQL 인젝션 방지, #{}만 허용)")
    void noDollarSubstitution() throws IOException {
        List<Path> violations = mapperXmlFiles().stream()
                .filter(path -> read(path).contains("${"))
                .toList();

        assertThat(violations).as("${}를 사용한 Mapper XML").isEmpty();
    }

    @Test
    @DisplayName("Mapper XML에서 SELECT * 를 쓰지 않는다")
    void noSelectAsterisk() throws IOException {
        List<Path> violations = mapperXmlFiles().stream()
                .filter(path -> read(path).replaceAll("\\s+", " ").toUpperCase().contains("SELECT * "))
                .toList();

        assertThat(violations).as("SELECT * 를 사용한 Mapper XML").isEmpty();
    }

    @Test
    @DisplayName("Mapper XML은 mapper/<도메인>/XxxMapper.xml 위치에 있다")
    void mapperXmlLocation() throws IOException {
        List<Path> violations = mapperXmlFiles().stream()
                .filter(path -> MAPPER_DIR.relativize(path).getNameCount() != 2
                        || !path.getFileName().toString().endsWith("Mapper.xml"))
                .toList();

        assertThat(violations).as("위치나 이름이 규칙과 다른 Mapper XML").isEmpty();
    }

    private static List<Path> mapperXmlFiles() throws IOException {
        // 아직 Mapper XML이 하나도 없으면 폴더가 없을 수 있다. 검사할 파일이 없으면 통과로 본다.
        if (Files.notExists(MAPPER_DIR)) {
            return List.of();
        }
        try (Stream<Path> paths = Files.walk(MAPPER_DIR)) {
            return paths.filter(path -> path.toString().endsWith(".xml")).toList();
        }
    }

    private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
