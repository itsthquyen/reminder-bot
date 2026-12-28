package vn.botnhacviec;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import vn.botnhacviec.support.ModuleRules;

import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

/** Các gói không gọi vòng nhau và không chạm vào phần impl của nhau. */
class ModuleBoundaryTest {

    private static final String ROOT = "vn.botnhacviec.";

    @BeforeEach
    void useOurRules() {
        System.setProperty("spring.modulith.detection-strategy", ModuleRules.class.getName());
    }

    @Test
    void modulesDoNotDependOnEachOtherInCircles() {
        ApplicationModules modules = ApplicationModules.of(BotApplication.class);
        assertThat(modules.stream().count()).as("số mô-đun đọc được").isGreaterThan(40);
        modules.verify();
    }

    @Test
    void modulesOnlyMeetThroughInterfaces() {
        JavaClasses classes = new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages("vn.botnhacviec");
        var broken = new TreeSet<String>();
        for (JavaClass from : classes) from.getDirectDependenciesFromSelf().stream()
                .map(dependency -> dependency.getTargetClass().getBaseComponentType())
                .filter(to -> to.getPackageName().startsWith(ROOT) && to.getPackageName().endsWith(".impl"))
                .filter(to -> !module(to).equals(module(from)))
                .forEach(to -> broken.add(from.getName() + " → " + to.getName()));
        assertThat(classes.size()).as("số lớp đọc được").isGreaterThan(1000);
        assertThat(broken).as("gọi thẳng vào impl của gói khác, hãy đi qua interface").isEmpty();
    }

    private static String module(JavaClass type) {
        String name = type.getPackageName();
        return name.startsWith(ROOT) ? name.substring(ROOT.length()).split("\\.")[0] : "";
    }
}
