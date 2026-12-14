import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


SCRIPT = Path(__file__).resolve().parents[1] / "scripts" / "openapi_op.py"


class OpenApiOutputTest(unittest.TestCase):
    def render(self, schema, *, common=(), params=(), body=None):
        media = {"application/json": {"schema": schema}}
        operation = {
            "parameters": params,
            "responses": {"200": {"content": media}},
        }
        if body:
            operation["requestBody"] = {"$ref": "#/components/requestBodies/Create"}
        doc = {
            "paths": {"/employees": {"parameters": common, "post": operation}},
            "components": {"requestBodies": {"Create": body}},
        }
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "spec.json"
            path.write_text(json.dumps(doc), encoding="utf-8")
            return subprocess.check_output(
                [sys.executable, "-I", "-X", "utf8", SCRIPT, path, "POST /employees"],
                encoding="utf-8",
            )

    def test_scalar_and_array(self):
        scalar = {"type": "integer", "format": "int64"}
        self.assertIn("integer(int64)", self.render(scalar))
        self.assertIn("integer(int64)", self.render({"type": "array", "items": scalar}))

    def test_inline_object_and_items(self):
        employee = {"required": ["name"], "properties": {"name": {"type": "string"}}}
        output = self.render({"properties": {
            "employee": employee, "team": {"type": "array", "items": employee}
        }})
        self.assertEqual(output.count("name: string | required"), 2)

    def test_parameter_override_preserves_other_locations(self):
        query = {"name": "id", "in": "query", "schema": {"type": "string"}}
        output = self.render({}, common=[query, dict(query, **{"in": "header"})],
                             params=[dict(query, schema={"type": "integer"})])
        self.assertIn("id (header) string", output)
        self.assertIn("id (query) integer", output)
        self.assertEqual(output.count("id ("), 2)

    def test_referenced_body(self):
        body = {"required": True, "content": {"application/json": {"schema": {"type": "string"}}}}
        output = self.render({}, body=body).split("[responses]")[0]
        self.assertIn("[requestBody] required", output)
        self.assertIn("string", output)
