package pitheguy.mcsrcdesktop.javadoc;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import pitheguy.mcsrcdesktop.util.Util;

import java.net.URI;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

public class JavaRuntimeExtractor {
    private static final Logger LOGGER = LogManager.getLogger(JavaRuntimeExtractor.class);

    private static CompletableFuture<Path> future;

    public static Path getJavaRuntime() {
        return future.join();
    }

    public static void start() {
        future = CompletableFuture.supplyAsync(JavaRuntimeExtractor::extractJavaRuntime);
    }

    // adapted from https://github.com/FabricMC/annotater/blob/26.3/filament/src/main/java/net/fabricmc/filament/task/JavaRuntimeJarTask.java
    private static Path extractJavaRuntime() {
        try {
            var output = Util.getAppDataDir().resolve("java_runtime.jar");
            if (Files.exists(output)) return output;
            var javaHome = System.getProperty("java.home");
            Files.createDirectories(output.getParent());

            try (var runtime = FileSystems.newFileSystem(URI.create("jrt:/"), Map.of("java.home", javaHome));
                 var modules = Files.list(runtime.getPath("/modules"));
                 var jar = new JarOutputStream(Files.newOutputStream(output))) {
                for (var module : modules.sorted().toList()) {
                    try (var files = Files.walk(module)) {
                        var classFiles = files.filter(path -> path.toString().endsWith(".class"))
                                .filter(Files::isRegularFile).sorted().toList();

                        for (var classFile : classFiles) {
                            String className = module.relativize(classFile).toString();

                            // The modules share this name, and the combined JAR is used as a classpath library.
                            if (className.equals("module-info.class")) {
                                continue;
                            }

                            var jarEntry = new JarEntry(className);
                            jarEntry.setTime(0);
                            jar.putNextEntry(jarEntry);
                            Files.copy(classFile, jar);
                            jar.closeEntry();
                        }
                    }
                }
            }
            return output;
        } catch (Exception e) {
            LOGGER.error("Failed to extract Java runtime", e);
            throw new IllegalStateException("Runtime extraction failed", e);
        }
    }
}
