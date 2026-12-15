package dev.ledgerflow.core.config;

import dev.ledgerflow.core.shared.adapter.in.web.ActingUserFilter;
import dev.ledgerflow.core.shared.adapter.in.web.ErrorResponse;
import dev.ledgerflow.core.shared.adapter.in.web.ServiceTokenFilter;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem.HttpMethod;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** What every operation of the published contract shares: authentication, acting user and error bodies. */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    private static final String SERVICE_TOKEN = "serviceToken";
    private static final String DESCRIPTION = """
            Accounting core of LedgerFlow. Amounts are strings with 2 decimals and dates are YYYY-MM-DD. \
            Request fields are snake_case, named like the forms they come from, and validation errors use the same names; \
            response fields are camelCase.""";

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("LedgerFlow ledger-core").version("v1").description(DESCRIPTION))
                // Fixed so the generated document does not depend on the host serving it.
                .servers(List.of(new Server().url("http://ledger-core:8080").description("Docker network")))
                .components(new Components().addSecuritySchemes(SERVICE_TOKEN, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER).name(ServiceTokenFilter.HEADER)))
                .addSecurityItem(new SecurityRequirement().addList(SERVICE_TOKEN));
    }

    @Bean
    OpenApiCustomizer commonContract() {
        return api -> {
            ModelConverters.getInstance(true).read(ErrorResponse.class).forEach(api.getComponents()::addSchemas);
            api.getPaths().forEach((path, item) -> item.readOperationsMap()
                    .forEach((method, operation) -> complete(path, method, operation)));
            api.setTags(api.getTags().stream().sorted(Comparator.comparing(Tag::getName)).toList());
            api.getComponents().getSchemas().forEach(OpenApiConfig::requireResponseProperties);
        };
    }

    private static void complete(String path, HttpMethod method, Operation operation) {
        operation.addParametersItem(new HeaderParameter().name(ActingUserFilter.HEADER).required(false)
                .description("User on whose behalf the call is made; only used for the audit log")
                .schema(new Schema<>().types(Set.of("integer")).format("int64")));

        boolean takesInput = operation.getParameters().size() > 1 || operation.getRequestBody() != null;
        if (takesInput) {
            error(operation, "400", "Invalid input");
        }
        error(operation, "401", "Missing or wrong service token");
        if (path.contains("{")) {
            error(operation, "404", "Not found, or owned by another company");
        }
        if (method != HttpMethod.GET) {
            error(operation, "409", "Refused by a business rule or a concurrent change");
        }
        if (operation.getRequestBody() != null) {
            error(operation, "415", "Body is not application/json");
        }
        error(operation, "500", "Unexpected error");
    }

    private static void error(Operation operation, String status, String description) {
        Schema<?> schema = new Schema<>().$ref("#/components/schemas/ErrorResponse");
        operation.getResponses().addApiResponse(status, new ApiResponse().description(description)
                .content(new Content().addMediaType("application/json", new MediaType().schema(schema))));
    }

    /** Responses always include every property; optional values are explicit nulls. */
    private static void requireResponseProperties(String name, Schema<?> schema) {
        Map<String, ?> properties = schema.getProperties();
        if (properties != null && !name.endsWith("Request") && !name.equals("ErrorResponse")) {
            schema.setRequired(new ArrayList<>(properties.keySet()));
        }
    }
}
