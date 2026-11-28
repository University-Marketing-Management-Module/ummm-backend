package com.ummm;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Build fails if a module uses another module's class that is NOT in its api package.
 * Package pattern: com.ummm.devN.<module>.<layer>  (shared/ is allowed for everyone).
 */
class ArchitectureTest {
  @Test
  void modulesOnlyUseOtherModulesApi() {
    JavaClasses classes = new ClassFileImporter().importPackages("com.ummm");
    List<String> violations = new ArrayList<>();
    for (JavaClass c : classes) {
      String[] s = c.getPackageName().split("\\.");
      if (s.length < 5 || !s[2].startsWith("dev")) continue;
      for (Dependency d : c.getDirectDependenciesFromSelf()) {
        String[] t = d.getTargetClass().getPackageName().split("\\.");
        if (t.length < 5 || !t[2].startsWith("dev")) continue;
        boolean sameModule = s[2].equals(t[2]) && s[3].equals(t[3]);
        if (!sameModule && !t[4].equals("api"))
          violations.add(c.getName() + " -> " + d.getTargetClass().getName());
      }
    }
    assertTrue(violations.isEmpty(), "Use only another module's api package:\n" + String.join("\n", violations));
  }
}
