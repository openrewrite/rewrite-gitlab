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

import static org.openrewrite.yaml.Assertions.yaml;

class AddTemplateTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe( new AddTemplate( "Jobs/SAST.gitlab-ci.yml" ) );
    }

    @DocumentExample
    @Test
    void addToExistingList() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                include:
                                  - template: Gradle.gitlab-ci.yml
                                """,
                        """
                                include:
                                  - template: Gradle.gitlab-ci.yml
                                  - template: Jobs/SAST.gitlab-ci.yml
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addNewWhereNoneExist() {
        //language=yaml
        rewriteRun(
                yaml(
                        "",
                        """
                                include:
                                  - template: Jobs/SAST.gitlab-ci.yml
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addBeforeTrailingRemote() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                include:
                                  - template: Gradle.gitlab-ci.yml
                                  - remote: https://example.com/infrastructure.yml
                                """,
                        """
                                include:
                                  - template: Gradle.gitlab-ci.yml
                                  - template: Jobs/SAST.gitlab-ci.yml
                                  - remote: https://example.com/infrastructure.yml
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addLastWhenRemoteIsFollowedByOtherIncludes() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                include:
                                  - remote: https://example.com/infrastructure.yml
                                  - template: Gradle.gitlab-ci.yml
                                """,
                        """
                                include:
                                  - remote: https://example.com/infrastructure.yml
                                  - template: Gradle.gitlab-ci.yml
                                  - template: Jobs/SAST.gitlab-ci.yml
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
                                    include:
                                      - template: Gradle.gitlab-ci.yml
                                      - template: Jobs/SAST.gitlab-ci.yml
                                    """,
                            source -> source.path( ".gitlab-ci.yml" )
                    )
            );
        }
    }
}
