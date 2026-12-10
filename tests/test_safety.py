import unittest
from core.safety import safe_workspace_path
from agents.router import route

class SafetyTests(unittest.TestCase):
    def test_rejects_escape(self):
        with self.assertRaises(ValueError):
            safe_workspace_path("../../Windows/System32")

    def test_video_route(self):
        self.assertEqual(route("Please analyze this YouTube video"), "video")

    def test_trading_route(self):
        self.assertEqual(route("Analyze XAUUSD"), "trading")

if __name__ == "__main__":
    unittest.main()
