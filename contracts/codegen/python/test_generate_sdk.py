"""Response selection must keep the declared return type and decoding strategy in agreement."""

import unittest
from typing import Literal
from unittest.mock import Mock

from pydantic import BaseModel, ConfigDict, Field, TypeAdapter

from generate_sdk import Operation, Resource, _resource_module, _response_type


class Answer(BaseModel):
    model_config = ConfigDict(populate_by_name=True)

    question_id: str = Field(alias="questionId")
    note: str | None = None


class RequestBodyTest(unittest.TestCase):
    def test_a_model_and_every_other_body_shape_is_sent_as_json(self) -> None:
        answer = Answer(question_id="7")
        wire = {"questionId": "7"}
        cases = [
            ("Answer", answer, wire),
            ("list[Answer]", [answer, answer], [wire, wire]),
            ("dict[str, Answer]", {"a": answer}, {"a": wire}),
            ("list[str]", ["x", "y"], ["x", "y"]),
            ('list[Literal["ON"]]', ["ON"], ["ON"]),
            ("str", "x", "x"),
            ("int", 3, 3),
        ]
        for body_type, body, expected in cases:
            with self.subTest(body_type):
                http = Mock()

                self._resource(body_type, http).send(body)

                self.assertEqual(expected, http.request.call_args.kwargs["json"])

    def _resource(self, body_type: str, http: Mock):
        op = Operation("PUT", "/things", "send", None, [], body_type, "None")
        source = _resource_module(Resource("thing", [op]), {"Answer": "thing"})
        # The imports name the generated package, which the test stands in for.
        code = "\n".join(line for line in source.splitlines() if not line.startswith("from "))
        namespace = {
            "Answer": Answer,
            "Final": object,
            "Literal": Literal,
            "TypeAdapter": TypeAdapter,
            "HttpTransport": object,
            "HttpMethod": Mock(),
            "ThingPaths": Mock(),
        }
        # "Final[...]" annotations are subscripted, so they are left unevaluated.
        exec("from __future__ import annotations\n" + code, namespace)
        return namespace["ThingResource"](http)


class ResponseSelectionTest(unittest.TestCase):
    def test_later_text_response_does_not_change_the_selected_json_response(
        self,
    ) -> None:
        responses = {
            "200": {
                "content": {
                    "application/json": {"schema": {"$ref": "#/components/schemas/Job"}}
                }
            },
            "202": {"content": {"text/plain": {"schema": {"type": "string"}}}},
        }
        self.assertEqual(("Job", "application/json"), _response_type(responses))

    def test_csv_is_selected_as_text(self) -> None:
        responses = {"200": {"content": {"text/csv": {"schema": {"type": "string"}}}}}
        self.assertEqual(("str", "text/csv"), _response_type(responses))

    def test_empty_success_body_is_not_replaced_by_a_later_text_body(self) -> None:
        responses = {
            "200": {"description": "No body"},
            "202": {"content": {"text/plain": {"schema": {"type": "string"}}}},
        }
        self.assertEqual(("None", None), _response_type(responses))

    def test_first_selected_media_type_controls_decoding(self) -> None:
        responses = {
            "200": {
                "content": {
                    "application/json": {"schema": {"type": "string"}},
                    "text/csv": {"schema": {"type": "string"}},
                }
            }
        }
        self.assertEqual(("str", "application/json"), _response_type(responses))


if __name__ == "__main__":
    unittest.main()
