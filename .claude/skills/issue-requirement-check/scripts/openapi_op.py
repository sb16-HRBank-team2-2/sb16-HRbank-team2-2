#!/usr/bin/env python3
"""OpenAPI(JSON) 명세에서 API 하나를 골라 요청과 응답 형식을 읽기 쉽게 출력한다.

사용법:
  python3 -I openapi_op.py <api-docs.json> <operationId>
  python3 -I openapi_op.py <api-docs.json> "GET /api/employees/{id}"
  python3 -I openapi_op.py <api-docs.json> --list [경로 접두사]

- operationId는 Swagger UI 주소의 마지막 조각이다 (#/<태그>/<operationId>).
- 응답과 요청 본문의 $ref 스키마를 펼쳐서 필드 이름, 타입, enum, required, 설명, 예시를 보여 준다.
- servers 항목을 함께 출력한다. 실제 API 호출 주소는 Swagger UI 주소가 아니라 servers[0].url 기준이다.
"""
import json
import sys

HTTP_METHODS = ("get", "post", "put", "patch", "delete", "head", "options")


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def resolve(doc, ref):
    node = doc
    for part in ref.lstrip("#/").split("/"):
        node = node[part]
    return node


def type_of(doc, schema):
    if "$ref" in schema:
        return schema["$ref"].rsplit("/", 1)[-1]
    t = schema.get("type", "object")
    if t == "array":
        return "array<" + type_of(doc, schema.get("items", {})) + ">"
    if "format" in schema:
        return f"{t}({schema['format']})"
    return t


def print_schema(doc, schema, indent="  ", seen=None):
    seen = set() if seen is None else seen
    if "$ref" in schema:
        name = schema["$ref"].rsplit("/", 1)[-1]
        if name in seen:
            print(f"{indent}(순환 참조: {name})")
            return
        seen = seen | {name}
        print(f"{indent}[{name}]")
        schema = resolve(doc, schema["$ref"])
    if schema.get("type") == "array" and "items" in schema:
        print(f"{indent}array of:")
        print_schema(doc, schema["items"], indent + "  ", seen)
        return
    for key in ("allOf", "oneOf", "anyOf"):
        for sub in schema.get(key, []):
            print(f"{indent}{key}:")
            print_schema(doc, sub, indent + "  ", seen)
    # 최상위 값과 배열 원소에는 타입을 표시할 상위 필드가 없다.
    if schema.get("type") in ("integer", "number", "boolean", "string", "null"):
        print(f"{indent}{type_of(doc, schema)}")
    required = set(schema.get("required", []))
    for name, prop in schema.get("properties", {}).items():
        parts = [type_of(doc, prop)]
        if name in required:
            parts.append("required")
        if "enum" in prop:
            parts.append("enum=" + "/".join(map(str, prop["enum"])))
        if prop.get("nullable"):
            parts.append("nullable")
        if "description" in prop:
            parts.append(prop["description"])
        if "example" in prop:
            parts.append("example=" + json.dumps(prop["example"], ensure_ascii=False))
        print(f"{indent}- {name}: " + " | ".join(parts))
        nested = prop.get("items", prop) if prop.get("type") == "array" else prop
        if any(k in nested for k in ("$ref", "properties", "items", "allOf", "oneOf", "anyOf")):
            print_schema(doc, nested, indent + "    ", seen)


def find_operation(doc, target):
    if " " in target.strip():
        method, path = target.strip().split(None, 1)
        op = doc.get("paths", {}).get(path, {}).get(method.lower())
        return (method.upper(), path, op) if op else None
    for path, ops in doc.get("paths", {}).items():
        for method, op in ops.items():
            if method in HTTP_METHODS and op.get("operationId") == target:
                return method.upper(), path, op
    return None


def main():
    if len(sys.argv) < 3:
        print(__doc__)
        sys.exit(2)
    doc = load(sys.argv[1])
    print("servers:", [s.get("url") for s in doc.get("servers", [])])

    if sys.argv[2] == "--list":
        prefix = sys.argv[3] if len(sys.argv) > 3 else ""
        for path, ops in doc.get("paths", {}).items():
            if path.startswith(prefix):
                for method, op in ops.items():
                    if method in HTTP_METHODS:
                        print(f"{method.upper():7} {path}  {op.get('operationId', '')}  {op.get('summary', '')}")
        return

    found = find_operation(doc, sys.argv[2])
    if not found:
        print(f"찾지 못함: {sys.argv[2]} (--list로 목록을 확인하세요)")
        sys.exit(1)
    method, path, op = found
    print(f"\n{method} {path}  operationId={op.get('operationId')}  tags={op.get('tags')}")
    print("summary:", op.get("summary", ""), "/", op.get("description", ""))

    print("\n[parameters]")
    # 경로 공통 선언을 먼저 읽고 이름과 위치가 모두 같은 항목만 덮어쓴다.
    parameters = {}
    for source in (doc["paths"][path], op):
        for param in source.get("parameters", []):
            p = resolve(doc, param["$ref"]) if "$ref" in param else param
            parameters[p["name"], p["in"]] = p
    for p in parameters.values():
        schema = p.get("schema", {})
        extra = []
        if "default" in schema:
            extra.append("default=" + json.dumps(schema["default"], ensure_ascii=False))
        if "enum" in schema:
            extra.append("enum=" + "/".join(map(str, schema["enum"])))
        for k in ("minimum", "maximum"):
            if k in schema:
                extra.append(f"{k}={schema[k]}")
        print(f"  - {p.get('name')} ({p.get('in')}) {type_of(doc, schema)}"
              f"{' required' if p.get('required') else ''} {' '.join(extra)} {p.get('description', '')}")

    body = op.get("requestBody")
    if body and "$ref" in body:
        body = resolve(doc, body["$ref"])
    if body:
        print("\n[requestBody]", "required" if body.get("required") else "optional")
        for ctype, media in body.get("content", {}).items():
            print(f"  content-type: {ctype}")
            print_schema(doc, media.get("schema", {}), "    ")

    print("\n[responses]")
    for code, resp in sorted(op.get("responses", {}).items()):
        resp = resolve(doc, resp["$ref"]) if "$ref" in resp else resp
        print(f"  {code}: {resp.get('description', '')}")
        for ctype, media in resp.get("content", {}).items():
            print(f"    content-type: {ctype}")
            print_schema(doc, media.get("schema", {}), "      ")


if __name__ == "__main__":
    main()
