"""Closed identities and exact receipt admission; no phone/model access."""
import copy
from pathlib import Path
import unittest
import model_profiles as profiles
import phone_acceptance as acceptance
import test_model_profiles as base_tests
EXPECTED = {'bonsai2-9b-q2_0': {'file': 'Ternary-Bonsai-2-9B-Q2_0.gguf', 'bytes': 2556640128, 'sha256': '1f884aa56aacd2bbbb2e4b7abaead2b1102b74a9c75a23fc33dab916813a384d', 'architecture': 'qwen35', 'exact': True}, 'orvena-4b-q4_k_m': {'file': 'Orvena-4B.Q4_K_M.gguf', 'bytes': 2783447904, 'sha256': 'c5d6df6e9a0828fa3068dfc6f6ca2ff6c4d950adc7e60e4b7202ece61595aa57', 'architecture': 'qwen35', 'exact': True}}
FRAQTL_ID = "qwen3.5-4b-fraqtl-q4_0-v2"
FRAQTL_EXPECTED = {"file":"Qwen3.5-4B-fraQtl-Q4_0-v2.gguf","bytes":2583180384,
    "sha256":"b1f0dd85921d06f8e2a908ba6d1d65e1644ba3e06701812fb2bc3279e5fcaa67",
    "architecture":"qwen35","exact":True}
ALL_EXPECTED = dict(EXPECTED, **{FRAQTL_ID:FRAQTL_EXPECTED})
LEGACY_IDS = ["lfm3-1.7b-qad-q4_0","minicpm5-2b-q4_k_m","spark-x2.6-4b-q4_k_m","gemma4-e4b-qat-q4_0","gemma4-e2b-qat-q4_0","nemotron-3.5-bolt-e4b-q4_k_m","lfm2.5-8b-a1b-q4_0","qwen3.5-4b-q4_0","qwen3.5-9b-q4_0","bonsai2-9b-q2_0","orvena-4b-q4_k_m","nanbeige4.2-3b-q4_k_m"]
CURRENT_IDS = LEGACY_IDS[:8] + [FRAQTL_ID] + LEGACY_IDS[8:]

class MobileAgentProfiles(unittest.TestCase):
    def test_exact_artifacts_across_host_java_native(self):
        root=Path(__file__).resolve().parents[1]
        java=(root/"src/org/trillionnium/hepta/local/ModelProfile.java").read_text()
        native=(root/"native/model-profile.h").read_text()
        for name,p in ALL_EXPECTED.items():
            with self.subTest(profile=name):
                self.assertEqual(profiles.profile(name),p)
                self.assertGreater(p["bytes"],2**31-1)
                for value in (name,p["file"],str(p["bytes"]),p["sha256"]):
                    self.assertIn(value,java);self.assertIn(value,native)
                snapshot=profiles.profile(name);snapshot["sha256"]="0"*64
                self.assertEqual(profiles.profile(name),p)
    def test_same_architecture_receipts_do_not_cross_authorize(self):
        for name,p in ALL_EXPECTED.items():
            with self.subTest(profile=name):
                value=base_tests.ProfileTests().native()
                value.update(model_profile=name,model_sha256_verified=p["sha256"],model_architecture=p["architecture"],model_bytes_verified=p["bytes"])
                value["prompt_budget"]["model_contract_sha256"]=p["sha256"]
                self.assertTrue(acceptance.native_budget_valid(value,4096,name))
                for other in ("qwen3.5-4b-q4_0","qwen3.5-9b-q4_0",*ALL_EXPECTED):
                    if other!=name:self.assertFalse(acceptance.native_budget_valid(value,4096,other))
                for field in ("input_ids_sha256","input_ids_passed_directly","tokenizer_source_commit"):
                    bad=copy.deepcopy(value);bad["prompt_budget"].pop(field)
                    self.assertFalse(acceptance.native_budget_valid(bad,4096,name))
    def test_no_family_alias_or_path_selection(self):
        for name in ("bonsai2","Bonsai2-9B","orvena","Orvena-4B","../Ternary-Bonsai-2-9B-Q2_0.gguf","fraQtl","qwen3.5-4b-fraqtl","../"+FRAQTL_EXPECTED["file"],None,28):
            with self.subTest(name=name),self.assertRaises(ValueError):profiles.profile(name)
    def test_legacy_order_and_default_retained(self):
        self.assertEqual(profiles.DEFAULT_PROFILE,"lfm3-1.7b-qad-q4_0")
        current=list(profiles.PROFILES)
        self.assertEqual(current,CURRENT_IDS)
        self.assertEqual(len(current),13)
        legacy=[name for name in current if name!=FRAQTL_ID]
        self.assertEqual(legacy,LEGACY_IDS)
        self.assertEqual(legacy[7:9],["qwen3.5-4b-q4_0","qwen3.5-9b-q4_0"])
        self.assertEqual(legacy[9:11],list(EXPECTED))
if __name__=="__main__":unittest.main()
