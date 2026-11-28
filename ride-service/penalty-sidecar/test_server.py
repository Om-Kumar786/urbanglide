import unittest
import server


class PenaltySidecarTest(unittest.TestCase):
    def setUp(self):
        server.pair_reward_history.clear()

    def test_driver_fault_awards_capped_customer_discount(self):
        code, res = server.evaluate_penalty({
            "rideId": 1,
            "passengerUsername": "passenger",
            "driverId": 1,
            "fare": 400.0,
            "faultBy": "DRIVER",
            "reason": "DRIVER_CANCELLED",
        })
        self.assertEqual(code, 200)
        self.assertEqual(res["driverPenalty"], 50.0)
        self.assertEqual(res["customerDiscount"], 50.0)  # 20% of 400 = 80 -> capped at 50
        self.assertEqual(res["driverBonus"], 0.0)
        self.assertFalse(res["collusionBlocked"])
        self.assertEqual(res["evaluatedBy"], "PENALTY-SIDECAR-PYTHON")

    def test_customer_fault_awards_driver_benefit(self):
        code, res = server.evaluate_penalty({
            "rideId": 2,
            "passengerUsername": "passenger",
            "driverId": 2,
            "fare": 150.0,
            "faultBy": "CUSTOMER",
            "reason": "CUSTOMER_NO_SHOW",
        })
        self.assertEqual(code, 200)
        self.assertEqual(res["customerPenalty"], 50.0)
        self.assertEqual(res["driverBonus"], 37.5)
        self.assertEqual(res["customerDiscount"], 0.0)
        self.assertFalse(res["collusionBlocked"])

    def test_anti_collusion_pair_cap_blocks_third_reward(self):
        payload = {
            "passengerUsername": "repeat_user",
            "driverId": 9,
            "fare": 200.0,
            "faultBy": "DRIVER",
            "reason": "DRIVER_CANCELLED",
        }
        _, first = server.evaluate_penalty(payload)
        _, second = server.evaluate_penalty(payload)
        _, third = server.evaluate_penalty(payload)

        self.assertEqual(first["customerDiscount"], 40.0)
        self.assertEqual(second["customerDiscount"], 40.0)
        self.assertTrue(third["collusionBlocked"])
        self.assertEqual(third["customerDiscount"], 0.0)

    def test_invalid_fault_returns_400(self):
        code, res = server.evaluate_penalty({
            "faultBy": "UNKNOWN",
            "reason": "NONE",
        })
        self.assertEqual(code, 400)
        self.assertIn("error", res)


if __name__ == "__main__":
    unittest.main()
