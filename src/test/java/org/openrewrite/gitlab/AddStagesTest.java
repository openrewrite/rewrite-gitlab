/*
 * Copyright 2024 the original author or authors.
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
package org.openrewrite.gitlab;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import java.util.List;

import static org.openrewrite.yaml.Assertions.yaml;

class AddStagesTest implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe( new AddStages( List.of( "build", "test", "deploy" ), false ) );
    }

    @DocumentExample
    @Test
    void addNew() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                """,
                        """
                                stages:
                                  - build
                                  - test
                                  - deploy
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void replaceExisting() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                stages:
                                  - build
                                """,
                        """
                                stages:
                                  - build
                                  - test
                                  - deploy
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void insertAfterListedStage() {
        //language=yaml
        rewriteRun(
                spec -> spec.recipe( new AddStages( List.of( "test", "security" ), null ) ),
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

    @Test
    void insertBeforeListedStage() {
        //language=yaml
        rewriteRun(
                spec -> spec.recipe( new AddStages( List.of( "lint", "build", "test" ), null ) ),
                yaml(
                        """
                                stages:
                                  - build
                                  - deploy
                                """,
                        """
                                stages:
                                  - lint
                                  - build
                                  - test
                                  - deploy
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addNewAfterInclude() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                include:
                                  - template: Gradle.gitlab-ci.yml

                                build:
                                  script: ./gradlew build
                                """,
                        """
                                include:
                                  - template: Gradle.gitlab-ci.yml
                                stages:
                                  - build
                                  - test
                                  - deploy

                                build:
                                  script: ./gradlew build
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addNewAtTopOfFile() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                build:
                                  script: ./gradlew build
                                """,
                        """
                                stages:
                                  - build
                                  - test
                                  - deploy
                                build:
                                  script: ./gradlew build
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void appendStageWithoutListedNeighbor() {
        //language=yaml
        rewriteRun(
                spec -> spec.recipe( new AddStages( List.of( "security" ), null ) ),
                yaml(
                        """
                                stages:
                                  - build
                                  - test
                                """,
                        """
                                stages:
                                  - build
                                  - test
                                  - security
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void insertBeforeListedStageAfterUnlistedOnes() {
        //language=yaml
        rewriteRun(
                spec -> spec.recipe( new AddStages( List.of( "lint", "build" ), null ) ),
                yaml(
                        """
                                stages:
                                  - prepare
                                  - build
                                """,
                        """
                                stages:
                                  - prepare
                                  - lint
                                  - build
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Nested
    class NoChange {
        @Test
        void noopWhenAlreadyPresent() {
            //language=yaml
            rewriteRun(
                    yaml(
                            """
                                    stages:
                                      - build
                                      - test
                                      - deploy
                                    """,
                            source -> source.path( ".gitlab-ci.yml" )
                    )
            );
        }

        @Test
        void retainExisting() {
            //language=yaml
            rewriteRun(
                    spec ->
                            spec.recipe( new AddStages( List.of( "build", "test", "deploy" ), true ) ),
                    yaml(
                            """
                                    stages:
                                      - build
                                    """,
                            source -> source.path( ".gitlab-ci.yml" )
                    )
            );
        }
    }
}
