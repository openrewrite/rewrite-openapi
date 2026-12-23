/*
 * Copyright 2024 the original author or authors.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * https://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.openrewrite.openapi.swagger;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.maven.Assertions.pomXml;

class SwaggerToOpenAPITest implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("org.openrewrite.openapi.swagger.SwaggerToOpenAPI")
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(), "swagger-annotations-1", "jakarta.ws.rs-api-3"))
                .afterParser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                        "swagger-annotations-2", "jakarta.ws.rs-api-3"));
    }

    @DocumentExample
    @Test
    void shouldChangeSwaggerArtifacts() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.ApiModel;
                                import io.swagger.annotations.ApiModelProperty;

                                @ApiModel(value="ApiModelExampleValue", description="ApiModelExampleDescription")
                                class Example {
                                  @ApiModelProperty(value = "ApiModelPropertyExampleValue", position = 1)
                                  private String example;
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.media.Schema;

                                @Schema(name="ApiModelExampleValue", description="ApiModelExampleDescription")
                                class Example {
                                  @Schema(description = "ApiModelPropertyExampleValue")
                                  private String example;
                                }
                                """
                ),
                //language=xml
                pomXml(
                        """
                                <project>
                                  <modelVersion>4.0.0</modelVersion>
                                  <groupId>com.example</groupId>
                                  <artifactId>demo</artifactId>
                                  <version>0.0.1-SNAPSHOT</version>
                                  <dependencies>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-annotations</artifactId>
                                      <version>1.6.14</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-models</artifactId>
                                      <version>1.6.14</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-core</artifactId>
                                      <version>1.6.14</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-jersey2-jaxrs</artifactId>
                                      <version>1.6.14</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-jaxrs</artifactId>
                                      <version>1.6.14</version>
                                    </dependency>
                                  </dependencies>
                                </project>
                                """,
                        after -> after.after(actual -> """
                                <project>
                                  <modelVersion>4.0.0</modelVersion>
                                  <groupId>com.example</groupId>
                                  <artifactId>demo</artifactId>
                                  <version>0.0.1-SNAPSHOT</version>
                                  <dependencies>
                                    <dependency>
                                      <groupId>io.swagger.core.v3</groupId>
                                      <artifactId>swagger-annotations</artifactId>
                                      <version>%1$s</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger.core.v3</groupId>
                                      <artifactId>swagger-models</artifactId>
                                      <version>%1$s</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger.core.v3</groupId>
                                      <artifactId>swagger-core</artifactId>
                                      <version>%1$s</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger.core.v3</groupId>
                                      <artifactId>swagger-jaxrs2</artifactId>
                                      <version>%1$s</version>
                                    </dependency>
                                  </dependencies>
                                </project>
                                """.formatted(Pattern.compile("<version>(2\\.2\\.[\\d.]+)</version>")
                                .matcher(actual)
                                .results()
                                .findFirst()
                                .get()
                                .group(1)))
                )
        );
    }

    @Test
    void loadYamlRecipesToTriggerValidation() {
        rewriteRun(
                spec -> spec.printRecipe(() -> System.out::println)
        );
    }

    @Test
    void migrateApiImplicitParam() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.ApiImplicitParam;

                                class Example {
                                  @ApiImplicitParam(name = "Foo", value = "Bar", required = true, allowEmptyValue = false, paramType = "Hi", dataTypeClass = String.class, example = "Example")
                                  public void create(Example foo) {
                                  }
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.Parameter;
                                import io.swagger.v3.oas.annotations.media.Schema;

                                class Example {
                                  @Parameter(name = "Foo", description = "Bar", required = true, allowEmptyValue = false, example = "Example", schema = @Schema(implementation = String.class))
                                  public void create(Example foo) {
                                  }
                                }
                                """
                )
        );
    }

    @Test
    void migrateApiParam() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.ApiParam;

                                class Example {
                                  @ApiParam(name = "foo", value = "Foo Object", required = false, defaultValue = "bar")
                                  private Integer foo;
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.Parameter;
                                import io.swagger.v3.oas.annotations.media.Schema;

                                class Example {
                                  @Parameter(name = "foo", description = "Foo Object", required = false, schema = @Schema(defaultValue = "bar"))
                                  private Integer foo;
                                }
                                """
                )
        );
    }

    @Test
    void migrateApiParamWithoutArguments() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.ApiParam;

                                class Example {
                                  @ApiParam
                                  private Integer foo;
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.Parameter;

                                class Example {
                                  @Parameter
                                  private Integer foo;
                                }
                                """
                )
        );
    }

    @Test
    void migrateApiParamWithoutArgumentsOnMethodParameter() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.ApiParam;

                                class Example {
                                  void create(@ApiParam Integer foo) {
                                  }
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.Parameter;

                                class Example {
                                  void create(@Parameter Integer foo) {
                                  }
                                }
                                """
                )
        );
    }

    /// Same test as [#migrateApiParam()] making sure the order of the annotation properties doesn't break the logic
    @Test
    void migrateApiParamDiffOrder() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.ApiParam;

                                class Example {
                                  @ApiParam(name = "foo", value = "Foo Object", defaultValue = "bar", required = false)
                                  private Integer foo;
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.Parameter;
                                import io.swagger.v3.oas.annotations.media.Schema;

                                class Example {
                                  @Parameter(name = "foo", description = "Foo Object", required = false, schema = @Schema(defaultValue = "bar"))
                                  private Integer foo;
                                }
                                """
                )
        );
    }

    @Test
    void migrateApiParamAllowableValues() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.ApiParam;

                                class Example {
                                  @ApiParam(name = "foo", value = "Foo Object", allowableValues = "foo, bar", required = false)
                                  private Integer foo;
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.Parameter;
                                import io.swagger.v3.oas.annotations.media.Schema;

                                class Example {
                                  @Parameter(name = "foo", description = "Foo Object", required = false, schema = @Schema(allowableValues = "foo, bar"))
                                  private Integer foo;
                                }
                                """
                )
        );
    }

    @Test
    void migrateApiParamMultiSchema() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.ApiParam;

                                class Example {
                                  @ApiParam(name = "foo", value = "Foo Object", allowableValues = "foo, bar", required = false, defaultValue = "bar")
                                  private Integer foo;
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.Parameter;
                                import io.swagger.v3.oas.annotations.media.Schema;

                                class Example {
                                  @Parameter(name = "foo", description = "Foo Object", required = false, schema = @Schema(allowableValues = "foo, bar", defaultValue = "bar"))
                                  private Integer foo;
                                }
                                """
                )
        );
    }

    @Test
    void migrateApiParamMultiSchemaWithTemplateLikeValue() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.ApiParam;

                                class Example {
                                  @ApiParam(name = "foo", value = "Foo Object", allowableValues = "#{foo}, #{bar}", required = false, defaultValue = "#{bar}")
                                  private String foo;
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.Parameter;
                                import io.swagger.v3.oas.annotations.media.Schema;

                                class Example {
                                  @Parameter(name = "foo", description = "Foo Object", required = false, schema = @Schema(allowableValues = "#{foo}, #{bar}", defaultValue = "#{bar}"))
                                  private String foo;
                                }
                                """
                )
        );
    }

    @Test
    void migrateApiParamMultiSchemaWithConstants() {
        rewriteRun(
                //language=java
                java(
                        """
                                package com.example;

                                public class Constants {
                                    public static final String VALUES = "foo, bar";
                                    public static final String DEFAULT = "bar";
                                }
                                """
                ),
                //language=java
                java(
                        """
                                import com.example.Constants;
                                import io.swagger.annotations.ApiParam;

                                class Example {
                                  @ApiParam(name = "foo", value = "Foo Object", allowableValues = Constants.VALUES, required = false, defaultValue = Constants.DEFAULT)
                                  private Integer foo;
                                }
                                """,
                        """
                                import com.example.Constants;
                                import io.swagger.v3.oas.annotations.Parameter;
                                import io.swagger.v3.oas.annotations.media.Schema;

                                class Example {
                                  @Parameter(name = "foo", description = "Foo Object", required = false, schema = @Schema(allowableValues = Constants.VALUES, defaultValue = Constants.DEFAULT))
                                  private Integer foo;
                                }
                                """
                )
        );
    }

    @Test
    void migrateSwaggerDefinitionsToOpenAPIDefinitionWithConstants() {
        rewriteRun(
                //language=java
                java(
                        """
                                package com.example;

                                public class Constants {
                                    public static final String HOST = "example.com";
                                    public static final String BASE_PATH = "/api";
                                }
                                """
                ),
                //language=java
                java(
                        """
                                import com.example.Constants;
                                import io.swagger.annotations.Info;
                                import io.swagger.annotations.SwaggerDefinition;

                                @SwaggerDefinition(
                                  basePath = Constants.BASE_PATH,
                                  host = Constants.HOST,
                                  info = @Info(title = "Example", version = "V1.0"),
                                  schemes = { SwaggerDefinition.Scheme.HTTP, SwaggerDefinition.Scheme.HTTPS })
                                class Example {
                                }
                                """,
                        """
                                import com.example.Constants;
                                import io.swagger.v3.oas.annotations.OpenAPIDefinition;
                                import io.swagger.v3.oas.annotations.info.Info;
                                import io.swagger.v3.oas.annotations.servers.Server;

                                @OpenAPIDefinition(
                                        servers = {
                                                @Server(url = "http://" + Constants.HOST + Constants.BASE_PATH),
                                                @Server(url = "https://" + Constants.HOST + Constants.BASE_PATH)
                                        },
                                        info = @Info(title = "Example", version = "V1.0")
                                )
                                class Example {
                                }
                                """
                )
        );
    }

    @Test
    void migrateSwaggerDefinitionsToOpenAPIDefinitionWithConstantHost() {
        rewriteRun(
                //language=java
                java(
                        """
                                package com.example;

                                public class Constants {
                                    public static final String HOST = "example.com";
                                }
                                """
                ),
                //language=java
                java(
                        """
                                import com.example.Constants;
                                import io.swagger.annotations.Info;
                                import io.swagger.annotations.SwaggerDefinition;

                                @SwaggerDefinition(
                                  basePath = "/api",
                                  host = Constants.HOST,
                                  info = @Info(title = "Example", version = "V1.0"),
                                  schemes = SwaggerDefinition.Scheme.HTTPS
                                )
                                class Example {
                                }
                                """,
                        """
                                import com.example.Constants;
                                import io.swagger.v3.oas.annotations.OpenAPIDefinition;
                                import io.swagger.v3.oas.annotations.info.Info;
                                import io.swagger.v3.oas.annotations.servers.Server;

                                @OpenAPIDefinition(
                                        servers = {
                                                @Server(url = "https://" + Constants.HOST + "/api")
                                        },
                                        info = @Info(title = "Example", version = "V1.0")
                                )
                                class Example {
                                }
                                """
                )
        );
    }

    @Test
    void migrateSwaggerDefinitionsToOpenAPIDefinitionSingleSchema() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.Info;
                                import io.swagger.annotations.SwaggerDefinition;
                                import jakarta.ws.rs.core.MediaType;

                                @SwaggerDefinition(
                                  basePath = "/api",
                                  host="example.com",
                                  info = @Info(title = "Example", version = "V1.0"),
                                  consumes = { MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML },
                                  produces = { MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML },
                                  schemes = SwaggerDefinition.Scheme.HTTPS
                                )
                                class Example {
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.OpenAPIDefinition;
                                import io.swagger.v3.oas.annotations.info.Info;
                                import io.swagger.v3.oas.annotations.servers.Server;

                                @OpenAPIDefinition(
                                        servers = {
                                                @Server(url = "https://example.com/api")
                                        },
                                        info = @Info(title = "Example", version = "V1.0")
                                )
                                class Example {
                                }
                                """
                )
        );
    }

    @Test
    void migrateSwaggerDefinitionsToOpenAPIDefinitionMultipleSchema() {
        rewriteRun(
                //language=java
                java(
                        """
                                import io.swagger.annotations.Info;
                                import io.swagger.annotations.SwaggerDefinition;
                                import jakarta.ws.rs.core.MediaType;

                                @SwaggerDefinition(
                                  basePath = "/api",
                                  host="example.com",
                                  info = @Info(title = "Example", version = "V1.0"),
                                  consumes = { MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML },
                                  produces = { MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML },
                                  schemes = { SwaggerDefinition.Scheme.HTTP, SwaggerDefinition.Scheme.HTTPS })
                                class Example {
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.OpenAPIDefinition;
                                import io.swagger.v3.oas.annotations.info.Info;
                                import io.swagger.v3.oas.annotations.servers.Server;

                                @OpenAPIDefinition(
                                        servers = {
                                                @Server(url = "http://example.com/api"),
                                                @Server(url = "https://example.com/api")
                                        },
                                        info = @Info(title = "Example", version = "V1.0")
                                )
                                class Example {
                                }
                                """
                )
        );
    }

    @Test
    void shouldUpdateSharedPropertyVersionNumberForSwaggerArtifacts() {
        rewriteRun(
                pomXml(
                        //language=xml
                        """
                                <project>
                                  <modelVersion>4.0.0</modelVersion>
                                  <groupId>com.example</groupId>
                                  <artifactId>demo-child</artifactId>
                                  <version>0.0.1-SNAPSHOT</version>
                                  <properties>
                                    <version.swagger>1.5.16</version.swagger>
                                  </properties>
                                  <dependencies>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-annotations</artifactId>
                                      <version>${version.swagger}</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-models</artifactId>
                                      <version>${version.swagger}</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-core</artifactId>
                                      <version>${version.swagger}</version>
                                    </dependency>
                                  </dependencies>
                                </project>
                                """,
                        spec -> spec.after(actual ->
                                assertThat(actual)
                                        .containsPattern("<version.swagger>2.2.\\d+</version.swagger>")
                                        .containsPattern("<groupId>io.swagger.core.v3</groupId>")
                                        .doesNotContainPattern("<groupId>io.swagger</groupId>")
                                        .doesNotContainPattern("<!--~~")
                                        .actual()
                        )
                )
        );
    }

    @Disabled
    @Test
    void shouldUpdateSharedPropertyVersionNumberForSwaggerArtifactsButIgnoreDependencyWithoutUpgradePath() {
        rewriteRun(
                pomXml(
                        //language=xml
                        """
                                <project>
                                  <modelVersion>4.0.0</modelVersion>
                                  <groupId>com.example</groupId>
                                  <artifactId>demo-child</artifactId>
                                  <version>0.0.1-SNAPSHOT</version>
                                  <properties>
                                    <version.swagger>1.5.16</version.swagger>
                                  </properties>
                                  <dependencies>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-annotations</artifactId>
                                      <version>${version.swagger}</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-models</artifactId>
                                      <version>${version.swagger}</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-mule</artifactId>
                                      <version>1.5.16</version>
                                    </dependency>
                                  </dependencies>
                                </project>
                                """,
                        spec -> spec.after(actual ->
                                assertThat(actual)
                                        .containsPattern("<version.swagger>2.2.\\d+</version.swagger>")
                                        .containsPattern("<groupId>io.swagger.core.v3</groupId>")
                                        .doesNotContainPattern("<groupId>io.swagger</groupId>")
                                        .doesNotContainPattern("<!--~~")
                                        .actual()
                        )
                )
        );
    }

    @Disabled
    @Test
    void shouldUpdateSharedPropertyVersionNumberForSwaggerArtifactsButFailsWhenDependencyHasNoUpgradePath() {
        rewriteRun(
                pomXml(
                        //language=xml
                        """
                                <project>
                                  <modelVersion>4.0.0</modelVersion>
                                  <groupId>com.example</groupId>
                                  <artifactId>demo-child</artifactId>
                                  <version>0.0.1-SNAPSHOT</version>
                                  <properties>
                                    <version.swagger>1.5.16</version.swagger>
                                  </properties>
                                  <dependencies>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-annotations</artifactId>
                                      <version>${version.swagger}</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-models</artifactId>
                                      <version>${version.swagger}</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-core</artifactId>
                                      <version>${version.swagger}</version>
                                    </dependency>
                                    <dependency>
                                      <groupId>io.swagger</groupId>
                                      <artifactId>swagger-mule</artifactId>
                                      <version>${version.swagger}</version>
                                    </dependency>
                                  </dependencies>
                                </project>
                                """,
                        spec -> spec.after(actual ->
                                assertThat(actual)
                                        .containsPattern("<version.swagger>2.2.\\d+</version.swagger>")
                                        .containsPattern("<groupId>io.swagger.core.v3</groupId>")
                                        .doesNotContainPattern("<groupId>io.swagger</groupId>")
                                        .doesNotContainPattern("<!--~~")
                                        .actual()
                        )
                )
        );
    }
}
