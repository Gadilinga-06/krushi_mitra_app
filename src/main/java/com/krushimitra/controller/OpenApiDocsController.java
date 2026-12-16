package com.krushimitra.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Live auto-synchronized OpenAPI 3.0.3 specification generator (/v3/api-docs)
 * derived directly from Spring MVC RequestMappingHandlerMapping.
 */
@Controller
public class OpenApiDocsController {

	private final RequestMappingHandlerMapping handlerMapping;

	public OpenApiDocsController(
			@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping) {
		this.handlerMapping = handlerMapping;
	}

	@GetMapping("/api-docs")
	public String apiExplorerPage() {
		return "api-docs";
	}

	@GetMapping(value = "/v3/api-docs", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> openApiSpec() {
		Map<String, Map<String, Object>> paths = new TreeMap<>();

		for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMapping.getHandlerMethods().entrySet()) {
			RequestMappingInfo info = entry.getKey();
			HandlerMethod method = entry.getValue();
			var patterns = info.getPatternValues();
			for (String path : patterns) {
				if (!path.startsWith("/api/") && !"/v3/api-docs".equals(path)) {
					continue;
				}
				Map<String, Object> pathItem = paths.computeIfAbsent(path, k -> new LinkedHashMap<>());
				var methods = info.getMethodsCondition().getMethods();
				if (methods.isEmpty()) {
					methods = java.util.Set.of(RequestMethod.GET);
				}
				String tag = method.getBeanType().getSimpleName().replace("Controller", "");
				for (RequestMethod httpMethod : methods) {
					Map<String, Object> operation = new LinkedHashMap<>();
					operation.put("tags", List.of(tag));
					operation.put("operationId", tag + "_" + method.getMethod().getName() + "_" + httpMethod.name());
					operation.put("summary", method.getMethod().getName());
					if (!path.startsWith("/api/auth/") && !"/api/health".equals(path) && !"/v3/api-docs".equals(path)) {
						operation.put("security", List.of(Map.of("bearerAuth", List.of())));
					}
					List<Map<String, Object>> params = extractPathParameters(path);
					if (!params.isEmpty()) {
						operation.put("parameters", params);
					}
					operation.put("responses", Map.of(
							"200", Map.of("description", "Success"),
							"401", Map.of("description", "Unauthorized"),
							"403", Map.of("description", "Forbidden")
					));
					pathItem.put(httpMethod.name().toLowerCase(), operation);
				}
			}
		}

		Map<String, Object> spec = new LinkedHashMap<>();
		spec.put("openapi", "3.0.3");
		spec.put("info", Map.of(
				"title", "Krushi Mitra AgriTech SaaS API",
				"version", "1.0.0",
				"description", "Multi-tenant REST API for Farmers, Agricultural Advisors, and Administrators."
		));
		spec.put("components", Map.of(
				"securitySchemes", Map.of(
						"bearerAuth", Map.of(
								"type", "http",
								"scheme", "bearer",
								"bearerFormat", "JWT"
						)
				)
		));
		spec.put("paths", paths);
		return ResponseEntity.ok(spec);
	}

	private List<Map<String, Object>> extractPathParameters(String path) {
		List<Map<String, Object>> params = new ArrayList<>();
		int idx = 0;
		while ((idx = path.indexOf('{', idx)) >= 0) {
			int end = path.indexOf('}', idx);
			if (end > idx + 1) {
				String name = path.substring(idx + 1, end);
				params.add(Map.of(
						"name", name,
						"in", "path",
						"required", true,
						"schema", Map.of("type", "string")
				));
				idx = end + 1;
			} else {
				break;
			}
		}
		return params;
	}
}
