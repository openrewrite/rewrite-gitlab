/*
 * Copyright 2026 the original author or authors.
 * <p>
 * Licensed under the Moderne Source Available License (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * https://docs.moderne.io/licensing/moderne-source-available-license
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.openrewrite.gitlab.search;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.yaml.Assertions.yaml;

class FindStageTest implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new FindStage("test"));
    }

    @DocumentExample
    @Test
    void findStage() {
        //language=yaml
        rewriteRun(
          yaml(
            """
              stages:
                - build
                - test
                - deploy
              """,
            """
              stages:
                - build
                - ~~>test
                - deploy
              """,
            source -> source.path(".gitlab-ci.yml")
          )
        );
    }

    @Test
    void findStageInInlineList() {
        //language=yaml
        rewriteRun(
          yaml(
            """
              stages: [build, "test", deploy]
              """,
            """
              stages: [build, ~~>"test", deploy]
              """,
            source -> source.path(".gitlab-ci.yml")
          )
        );
    }

    @Test
    void findStageBelowSpecHeader() {
        //language=yaml
        rewriteRun(
          yaml(
            """
              spec:
                inputs:
                  environment:
              ---
              stages:
                - test
              """,
            """
              spec:
                inputs:
                  environment:
              ---
              stages:
                - ~~>test
              """,
            source -> source.path(".gitlab-ci.yml")
          )
        );
    }

    @Nested
    class AsPreconditionOfAddStages {
        @ParameterizedTest
        @ValueSource(strings = {"[test, security]", "[lint, test]"})
        void leaveFileWithoutStageUntouched(String stages) {
            //language=yaml
            rewriteRun(
              spec -> addStagesNextToTest(spec, stages),
              yaml(
                """
                  stages:
                    - build
                    - test-e2e
                  """,
                source -> source.path(".gitlab-ci.yml")
              )
            );
        }

        @Test
        void addAfterStage() {
            //language=yaml
            rewriteRun(
              spec -> addStagesNextToTest(spec, "[test, security]"),
              yaml(
                """
                  stages:
                    - build
                    - test
                    - deploy
                  """,
                """
                  stages:
                    - build
                    - test
                    - security
                    - deploy
                  """,
                source -> source.path(".gitlab-ci.yml")
              )
            );
        }

        @Test
        void addBeforeStage() {
            //language=yaml
            rewriteRun(
              spec -> addStagesNextToTest(spec, "[lint, test]"),
              yaml(
                """
                  stages:
                    - build
                    - test
                  """,
                """
                  stages:
                    - build
                    - lint
                    - test
                  """,
                source -> source.path(".gitlab-ci.yml")
              )
            );
        }

        private void addStagesNextToTest(RecipeSpec spec, String stages) {
            spec.recipeFromYaml(
              """
                type: specs.openrewrite.org/v1beta/recipe
                name: org.openrewrite.gitlab.AddStagesNextToTest
                displayName: Add stages next to test
                description: Add stages next to test.
                preconditions:
                  - org.openrewrite.gitlab.search.FindStage:
                      stage: test
                recipeList:
                  - org.openrewrite.gitlab.AddStages:
                      stages: %s
                """.formatted(stages),
              "org.openrewrite.gitlab.AddStagesNextToTest"
            );
        }
    }

    @Nested
    class NoChange {
        @Test
        void partOfStageName() {
            //language=yaml
            rewriteRun(
              yaml(
                """
                  stages:
                    - test-e2e
                    - integration-test
                  """,
                source -> source.path(".gitlab-ci.yml")
              )
            );
        }

        @Test
        void stageOnlyUsedByJob() {
            //language=yaml
            rewriteRun(
              yaml(
                """
                  unit:
                    stage: test
                    script: ./gradlew test
                  """,
                source -> source.path(".gitlab-ci.yml")
              )
            );
        }

        @Test
        void stagesKeyInsideJob() {
            //language=yaml
            rewriteRun(
              yaml(
                """
                  stages:
                    - build
                  unit:
                    variables:
                      stages:
                        - test
                    stages:
                      - test
                  """,
                source -> source.path(".gitlab-ci.yml")
              )
            );
        }

        @Test
        void otherFile() {
            //language=yaml
            rewriteRun(
              yaml(
                """
                  stages:
                    - test
                  """,
                source -> source.path("azure-pipelines.yml")
              )
            );
        }
    }
}
