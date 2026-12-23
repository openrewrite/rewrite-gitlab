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
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.yaml.Assertions.yaml;

class FindStageTest implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe( new FindStage( "test" ) );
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
                        source -> source.path( ".gitlab-ci.yml" )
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
                        source -> source.path( ".gitlab-ci.yml" )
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
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Nested
    class AsPreconditionOfAddStages {
        @Test
        void leaveFileWithoutStageUntouched() {
            //language=yaml
            rewriteRun(
                    spec -> addSecurityAfterTest( spec ),
                    yaml(
                            """
                                    stages:
                                      - build
                                      - test-e2e
                                    """,
                            source -> source.path( ".gitlab-ci.yml" )
                    )
            );
        }

        @Test
        void addAfterStage() {
            //language=yaml
            rewriteRun(
                    spec -> addSecurityAfterTest( spec ),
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
                            source -> source.path( ".gitlab-ci.yml" )
                    )
            );
        }

        private void addSecurityAfterTest(RecipeSpec spec) {
            spec.recipeFromYaml(
                    """
                            type: specs.openrewrite.org/v1beta/recipe
                            name: org.openrewrite.gitlab.AddSecurityAfterTest
                            displayName: Add security after test
                            description: Add security after test.
                            preconditions:
                              - org.openrewrite.gitlab.search.FindStage:
                                  stage: test
                            recipeList:
                              - org.openrewrite.gitlab.AddStages:
                                  stages: [test, security]
                            """,
                    "org.openrewrite.gitlab.AddSecurityAfterTest"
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
                            source -> source.path( ".gitlab-ci.yml" )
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
                            source -> source.path( ".gitlab-ci.yml" )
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
                            source -> source.path( ".gitlab-ci.yml" )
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
                            source -> source.path( "azure-pipelines.yml" )
                    )
            );
        }
    }
}
