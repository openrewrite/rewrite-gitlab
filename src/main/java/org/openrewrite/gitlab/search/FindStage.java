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

import lombok.EqualsAndHashCode;
import lombok.Value;
import org.openrewrite.*;
import org.openrewrite.gitlab.IsGitLabCiFile;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.marker.SearchResult;
import org.openrewrite.yaml.JsonPathMatcher;
import org.openrewrite.yaml.YamlIsoVisitor;
import org.openrewrite.yaml.tree.Yaml;

@EqualsAndHashCode(callSuper = false)
@Value
public class FindStage extends Recipe {
    private static final JsonPathMatcher STAGES = new JsonPathMatcher( "$.stages" );

    @Option(displayName = "Stage",
            description = "The exact name of the stage to look for.",
            example = "test")
    String stage;

    String displayName = "Find GitLab stage";

    String description = "Find a stage in the `stages` list of `.gitlab-ci.yml`.";

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check( new IsGitLabCiFile(), new YamlIsoVisitor<ExecutionContext>() {
            @Override
            public Yaml.Mapping.Entry visitMappingEntry(Yaml.Mapping.Entry entry, ExecutionContext ctx) {
                Yaml.Mapping.Entry e = super.visitMappingEntry( entry, ctx );
                if (e.getValue() instanceof Yaml.Sequence && STAGES.matches( getCursor() )) {
                    Yaml.Sequence stages = (Yaml.Sequence) e.getValue();
                    return e.withValue( stages.withEntries( ListUtils.map( stages.getEntries(), it ->
                            isStage( it.getBlock() ) ? it.withBlock( SearchResult.found( it.getBlock() ) ) : it ) ) );
                }
                return e;
            }

            private boolean isStage(Yaml.Block block) {
                return block instanceof Yaml.Scalar && stage.equals( ((Yaml.Scalar) block).getValue() );
            }
        } );
    }
}
