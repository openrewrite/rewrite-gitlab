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
import org.openrewrite.Issue;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import java.util.List;

import static org.openrewrite.yaml.Assertions.yaml;

class AddComponentTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(
                new AddComponent(
                        "$CI_SERVER_FQDN/components/opentofu/full-pipeline",
                        "0.10.0",
                        List.of( "version: 0.10.0", "opentofu_version: 1.6.1" ) ) );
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
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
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
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addWhenOnlyPathPrefixMatches() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                include:
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline-extras@0.10.0
                                """,
                        """
                                include:
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline-extras@0.10.0
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Issue("https://github.com/openrewrite/rewrite-gitlab/issues/22")
    @Test
    void addWithoutInputs() {
        //language=yaml
        rewriteRun(
                spec -> spec.recipe(
                        new AddComponent(
                                "$CI_SERVER_FQDN/components/opentofu/full-pipeline",
                                "0.10.0",
                                null ) ),
                yaml(
                        """
                                include:
                                  - template: Gradle.gitlab-ci.yml
                                """,
                        """
                                include:
                                  - template: Gradle.gitlab-ci.yml
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addNewIncludeAtTopOfFile() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                variables:
                                  GRADLE_OPTS: -Dorg.gradle.daemon=false

                                build:
                                  script: ./gradlew build
                                """,
                        """
                                include:
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
                                variables:
                                  GRADLE_OPTS: -Dorg.gradle.daemon=false

                                build:
                                  script: ./gradlew build
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addNewIncludeBelowFileHeader() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                # yaml-language-server: $schema=https://gitlab.com/gitlab-org/gitlab/-/raw/master/app/assets/javascripts/editor/schema/ci.json

                                # Build the project
                                build:
                                  script: ./gradlew build
                                """,
                        """
                                # yaml-language-server: $schema=https://gitlab.com/gitlab-org/gitlab/-/raw/master/app/assets/javascripts/editor/schema/ci.json

                                include:
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
                                # Build the project
                                build:
                                  script: ./gradlew build
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void leaveSpecHeaderUntouched() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                spec:
                                  inputs:
                                    stage:
                                      default: test
                                ---
                                build:
                                  script: ./gradlew build
                                """,
                        """
                                spec:
                                  inputs:
                                    stage:
                                      default: test
                                ---
                                include:
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
                                build:
                                  script: ./gradlew build
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addToListOfFileNames() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                include:
                                  - build.yml
                                """,
                        """
                                include:
                                  - build.yml
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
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
                                  - local: .defaults.yml
                                  - remote: https://example.com/infrastructure.yml
                                """,
                        """
                                include:
                                  - local: .defaults.yml
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
                                  - remote: https://example.com/infrastructure.yml
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addBeforeMultipleTrailingRemotes() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                include:
                                  - local: .defaults.yml
                                  - remote: https://example.com/network.yml
                                  - remote: https://example.com/infrastructure.yml
                                build:
                                  script: ./gradlew build
                                """,
                        """
                                include:
                                  - local: .defaults.yml
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
                                  - remote: https://example.com/network.yml
                                  - remote: https://example.com/infrastructure.yml
                                build:
                                  script: ./gradlew build
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addBeforeRemoteWithRules() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                include:
                                  - local: .defaults.yml
                                  - rules:
                                      - if: $CI_COMMIT_BRANCH == $CI_DEFAULT_BRANCH
                                    remote: https://example.com/infrastructure.yml
                                """,
                        """
                                include:
                                  - local: .defaults.yml
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
                                  - rules:
                                      - if: $CI_COMMIT_BRANCH == $CI_DEFAULT_BRANCH
                                    remote: https://example.com/infrastructure.yml
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addBeforeOnlyRemotes() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                include:
                                  - remote: https://example.com/infrastructure.yml
                                """,
                        """
                                include:
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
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
                                  - local: .defaults.yml
                                """,
                        """
                                include:
                                  - remote: https://example.com/infrastructure.yml
                                  - local: .defaults.yml
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
                                """,
                        source -> source.path( ".gitlab-ci.yml" )
                )
        );
    }

    @Test
    void addBeforeTrailingRemoteUrl() {
        //language=yaml
        rewriteRun(
                yaml(
                        """
                                include:
                                  - build.yml
                                  - https://example.com/infrastructure.yml
                                """,
                        """
                                include:
                                  - build.yml
                                  - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                    inputs:
                                      version: 0.10.0
                                      opentofu_version: 1.6.1
                                  - https://example.com/infrastructure.yml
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
                                      - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.10.0
                                        inputs:
                                          version: 0.10.0
                                          opentofu_version: 1.6.1
                                    """,
                            source -> source.path( ".gitlab-ci.yml" )
                    )
            );
        }

        @Test
        void noopWhenOtherVersionPresent() {
            //language=yaml
            rewriteRun(
                    yaml(
                            """
                                    include:
                                      - template: Gradle.gitlab-ci.yml
                                      - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.9.0
                                        inputs:
                                          version: 0.9.0
                                    """,
                            source -> source.path( ".gitlab-ci.yml" )
                    )
            );
        }

        @Test
        void noopWhenOtherVersionPresentBeforeTrailingRemote() {
            //language=yaml
            rewriteRun(
                    yaml(
                            """
                                    include:
                                      - component: $CI_SERVER_FQDN/components/opentofu/full-pipeline@0.9.0
                                      - remote: https://example.com/infrastructure.yml
                                    """,
                            source -> source.path( ".gitlab-ci.yml" )
                    )
            );
        }
    }
}
