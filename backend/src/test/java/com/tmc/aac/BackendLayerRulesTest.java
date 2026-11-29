package com.tmc.aac;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BackendLayerRulesTest {

	@Test
	void mainSourcesRespectCleanArchitectureInwardDependencyAndAcyclicModuleRules() throws IOException {
		Path root = resolveSourceRoot();
		List<String> violations = new ArrayList<>();

		try (Stream<Path> paths = Files.walk(root)) {
			List<Path> javaFiles = paths.filter(p -> p.toString().endsWith(".java")).toList();
			for (Path file : javaFiles) {
				String relative = root.relativize(file).toString().replace('\\', '/');
				List<String> imports = Files.readAllLines(file).stream()
						.map(String::trim)
						.filter(line -> line.startsWith("import ") && line.endsWith(";"))
						.map(line -> line.substring("import ".length(), line.length() - 1).trim())
						.toList();

				checkRules(relative, imports, violations);
			}
		}

		assertTrue(violations.isEmpty(), "Clean Architecture layer violations:\n" + String.join("\n", violations));
	}

	private static Path resolveSourceRoot() {
		Path direct = Path.of("src/main/java/com/tmc/aac");
		if (Files.isDirectory(direct)) {
			return direct;
		}
		Path fromRepoRoot = Path.of("backend/src/main/java/com/tmc/aac");
		if (Files.isDirectory(fromRepoRoot)) {
			return fromRepoRoot;
		}
		throw new IllegalStateException("Could not locate backend main source directory");
	}

	private static void checkRules(String relative, List<String> imports, List<String> violations) {
		if (relative.contains("/domain/")) {
			for (String imp : imports) {
				if (imp.startsWith("org.springframework.")
						|| imp.startsWith("jakarta.persistence.")
						|| imp.startsWith("jakarta.transaction.")
						|| imp.contains(".application.")
						|| imp.contains(".port.")
						|| imp.contains(".infrastructure.")) {
					violations.add(relative + " (domain) must not import " + imp);
				}
			}
		}

		if (relative.contains("/port/")) {
			for (String imp : imports) {
				if (imp.startsWith("org.springframework.")
						|| imp.startsWith("jakarta.persistence.")
						|| imp.contains(".application.")
						|| imp.contains(".infrastructure.")) {
					violations.add(relative + " (port) must not import " + imp);
				}
			}
		}

		if (relative.contains("/application/")) {
			for (String imp : imports) {
				if (imp.contains(".infrastructure.")
						|| imp.equals("org.springframework.beans.factory.annotation.Value")) {
					violations.add(relative + " (application) must not import " + imp);
				}
			}
		}

		if (relative.startsWith("infrastructure/web/")) {
			for (String imp : imports) {
				if (imp.contains(".persistence.")
						|| imp.contains(".adapter.")
						|| imp.startsWith("jakarta.persistence.")
						|| imp.startsWith("org.springframework.web.client.")) {
					violations.add(relative + " (web controller) must not import " + imp);
				}
			}
		}

		if (relative.startsWith("shared/")) {
			for (String imp : imports) {
				if (imp.startsWith("org.springframework.")
						|| (imp.startsWith("com.tmc.aac.") && !imp.startsWith("com.tmc.aac.shared."))) {
					violations.add(relative + " (shared) must remain framework- and module-independent: " + imp);
				}
			}
		}

		enforceModuleDag(relative, imports, violations);
	}

	private static void enforceModuleDag(String relative, List<String> imports, List<String> violations) {
		int slash = relative.indexOf('/');
		if (slash <= 0) {
			return;
		}
		String module = relative.substring(0, slash);
		Set<String> leafModules = Set.of("identity", "gate", "shift", "reporting", "hrsync");
		if (leafModules.contains(module)) {
			String ownPrefix = "com.tmc.aac." + module + ".";
			for (String imp : imports) {
				if (imp.startsWith("com.tmc.aac.")
						&& !imp.startsWith(ownPrefix)
						&& !imp.startsWith("com.tmc.aac.shared.")) {
					violations.add(relative + " (" + module + ") may depend only on shared, found " + imp);
				}
			}
		} else if ("attendance".equals(module)) {
			for (String imp : imports) {
				if (imp.startsWith("com.tmc.aac.")
						&& !imp.startsWith("com.tmc.aac.attendance.")
						&& !imp.startsWith("com.tmc.aac.identity.")
						&& !imp.startsWith("com.tmc.aac.gate.")
						&& !imp.startsWith("com.tmc.aac.shift.")
						&& !imp.startsWith("com.tmc.aac.shared.")) {
					violations.add(relative + " (attendance) must not depend on " + imp);
				}
			}
		}
	}
}
