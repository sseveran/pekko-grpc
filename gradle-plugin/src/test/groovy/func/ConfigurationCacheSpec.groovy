/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * license agreements; and to You under the Apache License, version 2.0:
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * This file is part of the Apache Pekko project, which was derived from Akka.
 */

package func

import helper.BaseSpec
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome

class ConfigurationCacheSpec extends BaseSpec {

    private static final List<String> CONFIG_CACHE_FLAGS = ["--configuration-cache", "--stacktrace"]
    private static final String BASELINE_VERSION_FOR_TEST = "1.0.3-dev"

    def setup() {
        System.setProperty("pekko.grpc.baseline.version", BASELINE_VERSION_FOR_TEST)
    }

    def cleanup() {
        System.clearProperty("pekko.grpc.baseline.version")
    }

    private BuildResult runWithConfigurationCache(String task) {
        GradleRunner.create()
            .forwardOutput()
            .withProjectDir(projectDir.root)
            .withArguments(CONFIG_CACHE_FLAGS + [task])
            .withPluginClasspath()
            .withDebug(true)
            .build()
    }

    def "plugin reuses configuration cache for compileJava"() {
        given:
        createBuildFolder()
        generateBuildScripts()
        new File(srcDir, "example.proto").text = "syntax = \"proto3\"; package example; message Ping { string name = 1; }"
        def javaDir = new File(projectDir.root, "src/main/java/example")
        javaDir.mkdirs()
        new File(javaDir, "Main.java").text = '''package example;

public class Main {}
'''

        when: "first execution stores configuration cache entry"
        BuildResult firstResult = runWithConfigurationCache("compileJava")

        then:
        firstResult.output.contains("Configuration cache entry stored.")
        firstResult.task(":compileJava").outcome == TaskOutcome.SKIPPED

        when: "second execution reuses cached configuration"
        BuildResult secondResult = runWithConfigurationCache("compileJava")

        then:
        secondResult.output.contains("Configuration cache entry reused.") || secondResult.output.contains("Reusing configuration cache.")
        secondResult.task(":compileJava").outcome == TaskOutcome.SKIPPED
        gradleVersion << ["8.14.0"]
    }
}
