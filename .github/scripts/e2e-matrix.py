#!/usr/bin/env python3
"""Print e2e matrix JSON or project names. Legacy Cucumber 4-7 is optional."""
import json
import os
import sys

CORE = [
    {"project_name": "gradle-junit4", "wi_rewrite_files": "java-examples/gradle-junit4/src/test/java/examples/AnnotationTests.java"},
    {"project_name": "gradle-junit5", "wi_rewrite_files": "java-examples/gradle-junit5/src/test/java/examples/AnnotationTests.java"},
    {"project_name": "gradle-junit6", "java_version": 17, "wi_rewrite_files": "java-examples/gradle-junit6/src/test/java/examples/AnnotationTests.java"},
    {"project_name": "gradle-testng", "wi_rewrite_files": "java-examples/gradle-testng/src/test/java/examples/AnnotationTests.java"},
    {"project_name": "jbehave-gradle-junit5", "wi_rewrite_files": "java-examples/jbehave-gradle-junit5/src/test/resources/stories/annotations-tests.story"},
    {"project_name": "jbehave-gradle-junit4", "wi_rewrite_files": "java-examples/jbehave-gradle-junit4/src/test/resources/stories/annotations-tests.story"},
    {"project_name": "jbehave-gradle-testng", "wi_rewrite_files": "java-examples/jbehave-gradle-testng/src/test/resources/stories/annotations-tests.story"},
    {"project_name": "cucumber8-gradle-testng", "java_version": 17, "wi_rewrite_files": "java-examples/cucumber8-gradle-testng/src/test/resources/features/annotations-tests.feature"},
    {"project_name": "cucumber8-gradle-junit4", "java_version": 17, "wi_rewrite_files": "java-examples/cucumber8-gradle-junit4/src/test/resources/features/annotations-tests.feature"},
    {"project_name": "cucumber8-gradle-junit5", "java_version": 17, "wi_rewrite_files": "java-examples/cucumber8-gradle-junit5/src/test/resources/examples/annotations-tests.feature"},
    {"project_name": "selenide-gradle-junit5", "needs_chrome": True, "wi_rewrite_files": "java-examples/selenide-gradle-junit5/src/test/java/ru/testit/samples/ExampleTests.java"},
    {"project_name": "appium-gradle-junit5", "java_version": 11, "needs_appium": True, "wi_rewrite_files": "java-examples/appium-gradle-junit5/src/test/java/ru/testit/samples/ExampleTests.java"},
    {"project_name": "serenity2-gradle-junit4", "wi_rewrite_files": ""},
    {"project_name": "serenity3-gradle-junit4", "wi_rewrite_files": ""},
]

LEGACY = [
    {"project_name": "cucumber7-gradle-testng", "wi_rewrite_files": "java-examples/cucumber7-gradle-testng/src/test/resources/features/annotations-tests.feature"},
    {"project_name": "cucumber7-gradle-junit4", "wi_rewrite_files": "java-examples/cucumber7-gradle-junit4/src/test/resources/features/annotations-tests.feature"},
    {"project_name": "cucumber7-gradle-junit5", "wi_rewrite_files": "java-examples/cucumber7-gradle-junit5/src/test/resources/examples/annotations-tests.feature"},
    {"project_name": "cucumber6-gradle-junit5", "wi_rewrite_files": "java-examples/cucumber6-gradle-junit5/src/test/resources/examples/annotations-tests.feature"},
    {"project_name": "cucumber6-gradle-junit4", "wi_rewrite_files": "java-examples/cucumber6-gradle-junit4/src/test/resources/features/annotations-tests.feature"},
    {"project_name": "cucumber6-gradle-testng", "wi_rewrite_files": "java-examples/cucumber6-gradle-testng/src/test/resources/features/annotations-tests.feature"},
    {"project_name": "cucumber5-gradle-junit4", "wi_rewrite_files": "java-examples/cucumber5-gradle-junit4/src/test/resources/features/annotations-tests.feature"},
    {"project_name": "cucumber5-gradle-junit5", "wi_rewrite_files": "java-examples/cucumber5-gradle-junit5/src/test/resources/examples/annotations-tests.feature"},
    {"project_name": "cucumber5-gradle-testng", "wi_rewrite_files": "java-examples/cucumber5-gradle-testng/src/test/resources/features/annotations-tests.feature"},
    {"project_name": "cucumber4-gradle-junit4", "wi_rewrite_files": "java-examples/cucumber4-gradle-junit4/src/test/resources/features/annotations-tests.feature"},
    {"project_name": "cucumber4-gradle-testng", "wi_rewrite_files": "java-examples/cucumber4-gradle-testng/src/test/resources/features/annotations-tests.feature"},
]


def include():
    items = list(CORE)
    if os.environ.get("LEGACY_CUCUMBERS", "").lower() == "true":
        items.extend(LEGACY)
    return items


def main():
    mode = sys.argv[1] if len(sys.argv) > 1 else "matrix"
    items = include()
    if mode == "projects":
        for item in items:
            print(item["project_name"])
        return
    json.dump({"include": items}, sys.stdout, separators=(",", ":"))
    sys.stdout.write("\n")


if __name__ == "__main__":
    main()
