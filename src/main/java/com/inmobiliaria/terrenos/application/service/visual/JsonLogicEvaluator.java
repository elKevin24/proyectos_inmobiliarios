package com.inmobiliaria.terrenos.application.service.visual;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Evaluador simple de JSONLogic (subset para reglas de pipeline).
 * Soporta: var, ==, !=, >, <, >=, <=, and, or, not, in, cat, substr, %, *, +, -, /.
 *
 * @author Kevin
 * @version 1.0.0
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JsonLogicEvaluator {

    private final ObjectMapper objectMapper;

    /**
     * Evalúa una expresión JSONLogic contra datos.
     *
     * @param rule    Expresión JSONLogic (Object o JsonNode)
     * @param data    Datos de contexto (Map)
     * @return        Resultado booleano
     */
    public boolean evaluate(Object rule, Object data) {
        if (rule == null) return true;

        JsonNode ruleNode = convertToJsonNode(rule);
        JsonNode dataNode = convertToJsonNode(data);

        try {
            Object result = evaluateNode(ruleNode, dataNode);
            return truthy(result);
        } catch (Exception e) {
            log.warn("[JsonLogic] Error evaluando regla: {}", e.getMessage());
            return false;
        }
    }

    private Object evaluateNode(JsonNode rule, JsonNode data) {
        if (!rule.isObject()) {
            return jsonNodeToJava(rule); // Valor literal (desenvolvuelto a tipo Java)
        }

        Iterator<String> fields = rule.fieldNames();
        if (!fields.hasNext()) return rule;

        String operator = fields.next();
        JsonNode params = rule.get(operator);

        return switch (operator) {
            case "var" -> getVar(params, data);
            case "==", "===" -> equal(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data));
            case "!=", "!==" -> !equal(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data));
            case ">" -> compare(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data)) > 0;
            case ">=" -> compare(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data)) >= 0;
            case "<" -> compare(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data)) < 0;
            case "<=" -> compare(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data)) <= 0;
            case "and" -> evaluateAnd(params, data);
            case "or" -> evaluateOr(params, data);
            case "not" -> !truthy(evaluateNode(
                    params.isArray() && params.size() == 1 ? params.get(0) : params, data));
            case "in" -> evaluateIn(params, data);
            case "cat" -> evaluateCat(params, data);
            case "+" -> add(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data));
            case "-" -> subtract(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data));
            case "*" -> multiply(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data));
            case "/" -> divide(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data));
            case "%" -> modulo(evaluateNode(params.get(0), data), evaluateNode(params.get(1), data));
            default -> {
                log.warn("[JsonLogic] Operador no soportado: {}", operator);
                yield false;
            }
        };
    }

    private Object getVar(JsonNode params, JsonNode data) {
        if (params.isTextual()) {
            String path = params.asText();
            if (path.isEmpty()) return data;
            return getValueByPath(data, path);
        } else if (params.isArray() && params.size() == 2) {
            // {"var": ["path", defaultValue]}
            String path = params.get(0).asText();
            Object value = getValueByPath(data, path);
            return value != null ? value : params.get(1);
        }
        return null;
    }

    private Object getValueByPath(JsonNode data, String path) {
        String[] parts = path.split("\\.");
        JsonNode current = data;
        for (String part : parts) {
            if (current == null || current.isNull()) return null;
            if (current.isArray()) {
                try {
                    int index = Integer.parseInt(part);
                    current = current.get(index);
                } catch (NumberFormatException e) {
                    return null;
                }
            } else {
                current = current.get(part);
            }
        }
        return current != null ? jsonNodeToJava(current) : null;
    }

    private Object jsonNodeToJava(JsonNode node) {
        if (node.isNull()) return null;
        if (node.isBoolean()) return node.asBoolean();
        if (node.isInt()) return node.asInt();
        if (node.isLong()) return node.asLong();
        if (node.isDouble()) return node.asDouble();
        if (node.isTextual()) return node.asText();
        if (node.isArray()) {
            List<Object> values = new java.util.ArrayList<>();
            for (JsonNode element : node) {
                values.add(jsonNodeToJava(element));
            }
            return values;
        }
        if (node.isObject()) {
            return objectMapper.convertValue(node, Map.class);
        }
        return null;
    }

    private boolean evaluateAnd(JsonNode params, JsonNode data) {
        if (!params.isArray()) return false;
        for (JsonNode param : params) {
            if (!truthy(evaluateNode(param, data))) return false;
        }
        return true;
    }

    private boolean evaluateOr(JsonNode params, JsonNode data) {
        if (!params.isArray()) return false;
        for (JsonNode param : params) {
            if (truthy(evaluateNode(param, data))) return true;
        }
        return false;
    }

    private boolean evaluateIn(JsonNode params, JsonNode data) {
        if (!params.isArray() || params.size() != 2) return false;
        Object needle = evaluateNode(params.get(0), data);
        Object haystack = evaluateNode(params.get(1), data);

        if (haystack instanceof Iterable) {
            for (Object item : (Iterable<?>) haystack) {
                if (equal(needle, item)) return true;
            }
        } else if (haystack instanceof Map) {
            return ((Map<?, ?>) haystack).containsKey(needle);
        }
        return false;
    }

    private String evaluateCat(JsonNode params, JsonNode data) {
        if (!params.isArray()) return "";
        StringBuilder sb = new StringBuilder();
        for (JsonNode param : params) {
            Object val = evaluateNode(param, data);
            sb.append(val != null ? val.toString() : "");
        }
        return sb.toString();
    }

    // Helpers numéricos
    private Object unwrap(Object o) {
        return o instanceof JsonNode node ? jsonNodeToJava(node) : o;
    }

    private int compare(Object a, Object b) {
        a = unwrap(a);
        b = unwrap(b);
        if (a == null && b == null) return 0;
        if (a == null) return -1;
        if (b == null) return 1;
        if (a instanceof Number && b instanceof Number) {
            return Double.compare(((Number) a).doubleValue(), ((Number) b).doubleValue());
        }
        return a.toString().compareTo(b.toString());
    }

    private Number add(Object a, Object b) { return num(a) + num(b); }
    private Number subtract(Object a, Object b) { return num(a) - num(b); }
    private Number multiply(Object a, Object b) { return num(a) * num(b); }
    private Number divide(Object a, Object b) { return num(a) / num(b); }
    private Number modulo(Object a, Object b) { return num(a) % num(b); }
    private double num(Object o) {
        o = unwrap(o);
        return o instanceof Number ? ((Number) o).doubleValue() : Double.parseDouble(o.toString());
    }

    private boolean equal(Object a, Object b) {
        a = unwrap(a);
        b = unwrap(b);
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        if (a instanceof Number && b instanceof Number) {
            return Double.compare(((Number) a).doubleValue(), ((Number) b).doubleValue()) == 0;
        }
        return a.equals(b);
    }

    private boolean truthy(Object o) {
        o = unwrap(o);
        if (o == null) return false;
        if (o instanceof Boolean) return (Boolean) o;
        if (o instanceof Number) return ((Number) o).doubleValue() != 0;
        if (o instanceof String) return !((String) o).isEmpty();
        if (o instanceof Iterable) return ((Iterable<?>) o).iterator().hasNext();
        if (o instanceof Map) return !((Map<?, ?>) o).isEmpty();
        return true;
    }

    private JsonNode convertToJsonNode(Object obj) {
        if (obj instanceof JsonNode) return (JsonNode) obj;
        return objectMapper.valueToTree(obj);
    }
}