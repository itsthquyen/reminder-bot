package vn.botnhacviec.support;

import org.springframework.modulith.core.ApplicationModuleDetectionStrategy;
import org.springframework.modulith.core.ApplicationModuleInformation;
import org.springframework.modulith.core.JavaPackage;
import org.springframework.modulith.core.NamedInterfaces;

import java.util.stream.Stream;

/**
 * Mỗi gói ngay dưới vn.botnhacviec là một mô-đun. Mặc định Spring Modulith coi mọi gói con là riêng tư,
 * ở đây mở hết, còn phần impl thì ModuleBoundaryTest kiểm riêng: thư viện tính gói con impl chung với service.
 */
public class ModuleRules implements ApplicationModuleDetectionStrategy {

    @Override
    public Stream<JavaPackage> getModuleBasePackages(JavaPackage root) {
        return root.getDirectSubPackages().stream();
    }

    @Override
    public NamedInterfaces detectNamedInterfaces(JavaPackage base, ApplicationModuleInformation information) {
        return NamedInterfaces.builder(base).recursive().matching("**").build();
    }
}
