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

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

class MigrateApiResponsesToApiResponsesTest implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("org.openrewrite.openapi.swagger.MigrateApiResponsesToApiResponses")
                .parser(parser("swagger-annotations-1"))
                .afterParser(parser("swagger-annotations-2"));
    }

    private static JavaParser.Builder<?, ?> parser(String... classpath) {
        return JavaParser.fromJavaVersion()
                .classpathFromResources(new InMemoryExecutionContext(), classpath)
                .dependsOn(
                        """
                                package org.springframework.http;
                                public class ResponseEntity<T> {}
                                """,
                        "class User {}"
                );
    }

    @DocumentExample
    @Test
    void convertApiResponseCodesToStrings() {
        //language=java
        rewriteRun(
                java(
                        """
                                import io.swagger.annotations.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(code = 200, message = "OK", response = User.class)
                                    ResponseEntity<User> method() { return null; }
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.media.Content;
                                import io.swagger.v3.oas.annotations.media.Schema;
                                import io.swagger.v3.oas.annotations.responses.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(responseCode = "200", description = "OK", content = @Content(mediaType = "application/json", schema = @Schema(implementation = User.class)))
                                    ResponseEntity<User> method() { return null; }
                                }
                                """
                )
        );
    }

    @Test
    void convertApiResponseListContainers() {
        //language=java
        rewriteRun(
                java(
                        """
                                import io.swagger.annotations.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(code = 200, message = "OK", responseContainer = "List", response = User.class)
                                    ResponseEntity<User> method() { return null; }
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.media.ArraySchema;
                                import io.swagger.v3.oas.annotations.media.Content;
                                import io.swagger.v3.oas.annotations.media.Schema;
                                import io.swagger.v3.oas.annotations.responses.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(responseCode = "200", description = "OK", content = @Content(mediaType = "application/json", array = @ArraySchema(uniqueItems = false, schema = @Schema(implementation = User.class))))
                                    ResponseEntity<User> method() { return null; }
                                }
                                """
                )
        );
    }

    @Test
    void convertApiResponseSetContainers() {
        //language=java
        rewriteRun(
                java(
                        """
                                import io.swagger.annotations.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(code = 200, message = "OK", response = User.class, responseContainer = "Set")
                                    ResponseEntity<User> method() { return null; }
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.media.ArraySchema;
                                import io.swagger.v3.oas.annotations.media.Content;
                                import io.swagger.v3.oas.annotations.media.Schema;
                                import io.swagger.v3.oas.annotations.responses.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(responseCode = "200", description = "OK", content = @Content(mediaType = "application/json", array = @ArraySchema(uniqueItems = true, schema = @Schema(implementation = User.class))))
                                    ResponseEntity<User> method() { return null; }
                                }
                                """
                )
        );
    }

    @Test
    void convertApiResponseContainerWithoutResponse() {
        //language=java
        rewriteRun(
                java(
                        """
                                import io.swagger.annotations.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(code = 200, message = "OK", responseContainer = "List")
                                    ResponseEntity<Void> method() { return null; }
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.responses.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(responseCode = "200", description = "OK")
                                    ResponseEntity<Void> method() { return null; }
                                }
                                """
                )
        );
    }

    @Test
    void convertApiResponseMapContainers() {
        //language=java
        rewriteRun(
                java(
                        """
                                import io.swagger.annotations.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(code = 200, message = "OK", responseContainer = "Map", response = User.class)
                                    ResponseEntity<User> method() { return null; }
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.media.Content;
                                import io.swagger.v3.oas.annotations.media.Schema;
                                import io.swagger.v3.oas.annotations.responses.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(responseCode = "200", description = "OK", content = @Content(mediaType = "application/json", schema = @Schema(type = "object", additionalPropertiesSchema = User.class)))
                                    ResponseEntity<User> method() { return null; }
                                }
                                """
                )
        );
    }

    @Test
    void noChangeOnAlreadyConverted() {
        rewriteRun(
                spec -> spec.parser(parser("swagger-annotations-2")),
                //language=java
                java(
                        """
                                import io.swagger.v3.oas.annotations.media.Content;
                                import io.swagger.v3.oas.annotations.media.Schema;
                                import io.swagger.v3.oas.annotations.responses.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(responseCode = "200", description = "OK", content = @Content(mediaType = "application/json", schema = @Schema(implementation = User.class)))
                                    ResponseEntity<User> method() { return null; }
                                }
                                """
                )
        );
    }

    @Test
    void convertApiResponseHeadersToHeaders() {
        //language=java
        rewriteRun(
                java(
                        """
                                import io.swagger.annotations.ApiResponse;
                                import io.swagger.annotations.ResponseHeader;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(code = 200, message = "OK", response = User.class, responseHeaders = @ResponseHeader(name = "Bar", description = "the Bar header", response=java.lang.String.class ))
                                    ResponseEntity<User> method() { return null; }
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.headers.Header;
                                import io.swagger.v3.oas.annotations.media.Content;
                                import io.swagger.v3.oas.annotations.media.Schema;
                                import io.swagger.v3.oas.annotations.responses.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(responseCode = "200", description = "OK", content = @Content(mediaType = "application/json", schema = @Schema(implementation = User.class)), headers = @Header(name = "Bar", description = "the Bar header", schema = @Schema(implementation = java.lang.String.class)))
                                    ResponseEntity<User> method() { return null; }
                                }
                                """
                )
        );
    }

    @Test
    void convertApiResponseMultipleHeadersToHeaders() {
        //language=java
        rewriteRun(
                java(
                        """
                                import io.swagger.annotations.ApiResponse;
                                import io.swagger.annotations.ResponseHeader;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(code = 200, message = "OK", response = User.class, responseHeaders = {@ResponseHeader(name = "Bar", description = "the Bar header", response=java.lang.String.class ), @ResponseHeader(name = "Foo", response=java.lang.String.class )})
                                    ResponseEntity<User> method() { return null; }
                                }
                                """,
                        """
                                import io.swagger.v3.oas.annotations.headers.Header;
                                import io.swagger.v3.oas.annotations.media.Content;
                                import io.swagger.v3.oas.annotations.media.Schema;
                                import io.swagger.v3.oas.annotations.responses.ApiResponse;
                                import org.springframework.http.ResponseEntity;

                                class A {
                                    @ApiResponse(responseCode = "200", description = "OK", content = @Content(mediaType = "application/json", schema = @Schema(implementation = User.class)), headers = {@Header(name = "Bar", description = "the Bar header", schema = @Schema(implementation = java.lang.String.class)), @Header(name = "Foo", schema = @Schema(implementation = java.lang.String.class))})
                                    ResponseEntity<User> method() { return null; }
                                }
                                """
                )
        );
    }
}
