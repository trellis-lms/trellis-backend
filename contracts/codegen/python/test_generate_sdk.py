"""Response selection must keep the declared return type and decoding strategy in agreement."""

import unittest

from generate_sdk import _response_type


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
