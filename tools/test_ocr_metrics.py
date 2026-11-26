import unittest
from ocr_metrics import evaluate, distance


class MetricsTest(unittest.TestCase):
    def test_script_substitution_is_an_error(self):
        self.assertEqual(distance('臺灣', '台湾'), 2)

    def test_insertions_deletions_and_substitutions(self):
        self.assertEqual(distance('你好', '你很好'), 1)
        self.assertEqual(distance('學習', '學'), 1)
        self.assertEqual(distance('中文', '中問'), 1)

    def test_aggregate_weights_by_characters(self):
        result = evaluate([dict(reference='你好', hypothesis='你'), dict(reference='中文', hypothesis='中文')])
        self.assertEqual(result['cer'], .25)

    def test_empty_ground_truth_rejected(self):
        with self.assertRaises(ValueError):
            evaluate([])
