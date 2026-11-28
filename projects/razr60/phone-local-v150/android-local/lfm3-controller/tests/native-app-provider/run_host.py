#!/usr/bin/env python3
"""Fresh actual NativeAppSession/Ctrip/TCG on original manual XML with explicit host boundaries."""
import argparse,hashlib,importlib.util,json,os,subprocess,time
from pathlib import Path
JSON_SHA256="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
EXPECTED_RESOURCE_NAMES=['actual_cold_home_subset_keeps_empty_label_and_exact_resource_target', 'resource_evidence_names_original_id_path_signature_and_no_inferred_label', 'ordinary_empty_text_policy_and_other_home_icons_remain_denied', 'exact_empty_pair_survives_actual_authorized_grammar', 'invented_visual_flight_label_is_rejected', 'stale_frame_cannot_reuse_empty_resource_pair', 'repeat_policy_removal_cannot_be_readded_by_resource_capability', 'wrong_native_phase_or_purpose_cannot_mint_resource_click', 'missing_neighbor_resource_refuses_home_identity', 'duplicate_flight_resource_refuses_ambiguous_identity', 'disabled_resource_refuses_click', 'overlapping_neighbor_refuses_grid_identity', 'changed_parent_path_refuses_grid_identity', 'wrong_widget_class_refuses_resource_identity', 'password_resource_refuses_click', 'selected_state_refuses_image_tile', 'incomplete_collection_cannot_authorize_resource_click', 'nonapplication_window_cannot_authorize_resource_click', 'changed_installed_app_is_rechecked_before_resource_action', 'model_action_must_still_supply_actual_dispatch_outcome']
RESOURCE_FIXTURE={'path': 'fixtures/ctrip-cold-home-grid.json', 'bytes': 10153, 'sha256': '8cae8ec8f3deb6e45f4c4778c6a6de9826aba383ffb7a572ea7ad9c08ac8eb58'}
EXTRA_SOURCES=['ObservationCaptureEvidence', "NativeSearchRole","NativeSearchPlanning","NativeSearchDecision","NativeSearchSession","PromptActionDomain","NativeAppEvidence","NativeAppDomain","NativeAppSession",'NativeXiaomiSearchInputObservation', "NativeActionSnapshotCheck","NativeAppObservation","NativeCtripFlightPage","NativeXiaomiProductPage"]
EXPECTED_NAMES=["actual_complete_flight_cards_keep_conditions_and_reject_promotional_or_clipped_cards", "actual_overlay_vetoes_visible_underlying_flight_cards", "actual_date16_uses_literal_month_day_not_todays_role_or_false_selected", "actual_empty_calendar_has_headers_but_never_day_targets", "owner_year_or_initial_form17_never_bypasses_actual_calendar_year_chain", "cached_goal_results_without_actual_task_query_never_complete", "actual_calendar_query_date_navigation_form_requery_final_chain", "terminal_exit_70_never_substitutes_normal0", "terminal_exit_124_never_substitutes_normal0", "terminal_exit_143_never_substitutes_normal0", "actual_query_after_year_read_does_not_imply_native_runtime_or_completion", "late_cancel_revokes_existing_native_success_candidate", "unknown_cleanup_revokes_native_success", "unreleased_virtual_display_revokes_native_success", "unrechecked_scope_revokes_native_success", "unrechecked_installed_app_revokes_native_success", "missing_parent_receipt_revokes_native_success", "foreign_worker_task_revokes_native_success", "malformed_worker_generation_revokes_native_success", "different_accepted_model_run_revokes_native_success", "different_accepted_model_step_revokes_native_success", "different_final_observation_revokes_native_success", "no_physical_parent_exit_revokes_native_success", "no_worker_started_revokes_native_success", "background_uuid_is_preserved_and_worker32_is_rejected", "foreign_frame_owner_is_rejected_before_query_progress", "equal_looking_replaced_target_hash_is_rejected", "different_background_generation_is_rejected", "incomplete_collection_cannot_grant_any_native_click", "replayed_old_observation_cannot_replace_current_native_frame", "installed_identity_changed_before_observation_is_rejected", "stale_undispatched_query_never_advances_query_proof", "rejected_dispatched_action_never_advances_query_proof", "pending_transition_has_its_actual_dispatch_relative_bound", "final_whole_tree_change_does_not_become_native_success", "final_overlay_revokes_existing_result_readiness", "unadmitted_native_click_cannot_escape_query_domain", "same_model_run_cannot_authorize_a_second_native_action", "quote_evidence_maps_are_deeply_immutable"]
EXPECTED_ADAPTER_NAMES=["actual_adapter_preserves_original_bounded_derived_product_card_label", "raw_description_and_price_are_not_replaced_by_derived_action_label", "empty_and_nonderived_card_cannot_grant_click", "bare_empty_node_keeps_empty_projection", "different_node_id_with_card_label_is_rejected", "substituted_full_title_instead_of_original_label_is_rejected", "different_observation_id_is_rejected", "different_package_is_rejected", "adapter_rejects_changed_background_generation", "adapter_rejects_equal_looking_replaced_selection_authority", "truncated_whole_collection_does_not_grant_bounded_label_click", "copied_parent_signature_geometry_and_selection_tuple_remain_exact"]
EXPECTED_IMAGE_MODAL_NAMES=['actual_saved_frame_classifies_shape_without_semantic_or_action_authority', 'actual_retained_identity_and_geometry_are_replayed', 'window_display_ids_and_scale_are_not_hardcoded', 'node_order_and_node_ids_are_not_position_selectors', 'wrong_immutable_owner_is_rejected', 'non_xiaomi_goal_is_rejected', 'foreign_node_package_is_unavailable', 'non_application_window_is_unavailable', 'unknown_window_metadata_is_unavailable', 'incomplete_collection_is_unavailable', 'truncated_collection_is_unavailable', 'fullscreen_or_screen_touching_bounds_are_not_inset', 'missing_or_extra_retained_node_rejects_modal', 'privacy_consent_login_text_and_description_never_match', 'derived_label_or_resource_id_rejects_modal', 'whitespace_is_observed_content_not_empty', 'native_child_paths_must_be_exact_observed_siblings', 'parent_class_must_be_same_frame_layout', 'missing_node_reference_is_rejected', 'other_widget_class_is_rejected', 'disabled_nonclickable_editable_password_or_scroll_node_is_rejected', 'selection_tuple_must_be_observed_and_all_false', 'top_image_must_match_actual_frame_edges', 'lower_image_must_be_square_and_centered', 'image_gap_must_be_positive_and_bounded', 'lower_image_must_match_frame_bottom', 'image_with_bounds_outside_window_is_not_usable', 'both_image_width_and_height_must_exceed_lower_image', 'unrelated_unknown_page_keeps_original_unrecognized_phase']
EXPECTED_XIAOMI_MODAL_SESSION_NAMES=['modal_session_grants_only_one_context_bound_back_not_image_click_or_result', 'modal_back_closes_only_on_fresh_supported_home_without_query_proof', 'modal_back_same_modal_after_dispatch_keeps_pending_and_zero_targets', 'modal_back_unknown_page_never_counts_as_dismissal', 'modal_back_search_input_is_not_the_required_home', 'modal_back_cached_result_cannot_create_query_proof', 'modal_back_cached_detail_cannot_create_price_completion', 'modal_back_original_fifteen_second_transition_deadline_is_preserved', 'modal_back_stale_undispatched_proposal_is_consumed_without_retry', 'modal_back_rejected_effect_invalidates_the_session', 'modal_back_requires_same_task_owner_generation_display', 'modal_back_incomplete_or_truncated_observation_has_no_navigation', 'modal_back_installed_identity_is_rechecked_before_model_action', 'modal_back_wrong_action_frame_or_package_is_rejected', 'modal_images_never_gain_click_or_done_success_authority', 'modal_back_retired_task_cannot_dispatch', 'modal_back_after_committed_product_query_is_not_admitted', 'modal_back_after_completed_home_return_cannot_be_repeated', 'modal_back_replayed_original_frame_cannot_prove_home_transition', 'modal_home_return_and_cleanup_alone_never_complete_price_goal', 'modal_home_query_card_detail_final_normal0_composition_remains_usable', 'modal_completed_price_chain_still_refuses_unknown_cleanup']
EXPECTED_CTRIP_CALENDAR_NAMES=['actual_foreground_xml_keeps_five_titles_as_four_month_facts', 'pair_evidence_is_deeply_immutable', 'actual_model_calendar_then_back_same_form_is_required_for_year', 'different_form_after_back_does_not_close_calendar_year', 'direct_calendar_without_model_date_action_cannot_prove_year', 'stale_undispatched_calendar_action_cannot_prove_year', 'actual_blank_background_frame_still_has_no_calendar_or_day', 'legacy_unique_calendar_and_original_roundtrip_still_pass', 'four_unique_headers_without_verified_pair_do_not_expand_year_gate', 'sticky_conflicting_year_is_rejected_even_when_all_labels_unique', 'sticky_conflicting_month_is_rejected', 'third_same_month_header_is_rejected', 'nonconsecutive_content_months_are_rejected', 'conflicting_content_year_is_rejected', 'invalid_month_literal_is_rejected', 'month_prefix_suffix_are_not_normalized', 'missing_actual_list_is_rejected', 'wrong_list_class_is_rejected', 'unscrollable_list_is_rejected', 'disabled_list_is_rejected', 'wrong_list_parent_is_rejected', 'sticky_wrong_sibling_branch_is_rejected', 'content_title_outside_same_list_is_rejected', 'content_wrong_row_depth_is_rejected', 'wrong_first_content_row_index_is_rejected', 'disabled_sticky_title_is_rejected', 'clickable_month_title_is_rejected', 'different_native_parent_class_is_rejected', 'nonempty_month_description_is_rejected', 'sticky_alignment_mismatch_is_rejected', 'content_not_clipped_at_list_top_is_rejected', 'content_overlapping_sticky_geometry_is_rejected', 'sticky_overlapping_next_month_is_rejected', 'content_geometry_not_ordered_is_rejected', 'foreign_same_resource_header_cannot_be_silently_omitted', 'offscreen_same_resource_header_cannot_be_silently_omitted', 'fifth_semantic_month_exceeds_verified_bound', 'truncated_collection_never_uses_sticky_pair']
EXPECTED_CTRIP_LOGIN_LOADING_NAMES=['actual_redacted_login_ax_recognized_without_any_effect_or_result', 'account_value_does_not_participate_in_recognition_or_public_projection', 'login_exact_authorized_grammar_only_wait_and_incomplete_done', 'login_button_agreement_return_and_done_success_are_refused', 'login_foreign_package_is_not_recognized', 'login_foreign_owner_is_not_recognized', 'login_wrong_installed_version_is_refused', 'login_wrong_installed_apk_is_refused', 'login_installed_identity_rechecked_before_observation', 'login_nonapplication_window_is_unavailable', 'login_unknown_window_metadata_is_unavailable', 'login_incomplete_collection_is_unavailable', 'login_truncated_collection_is_unavailable', 'each_required_login_anchor_is_required', 'login_wrong_resource_text_or_class_is_unavailable', 'duplicate_and_foreign_duplicate_login_anchors_are_not_silently_ignored', 'offscreen_login_anchor_is_unavailable', 'disabled_password_editable_scrollable_and_selection_changes_are_unavailable', 'missing_selection_tuple_cannot_recognize_login', 'login_anchors_require_same_observed_scroll_container', 'login_agreement_indicator_requires_same_parent_and_bounds', 'overlapping_login_controls_are_unavailable', 'login_mixed_with_flight_form_result_home_or_calendar_is_unavailable', 'unknown_page_does_not_gain_login_or_flight_capability', 'pending_query_login_reports_blocker_without_creating_query_or_result', 'pending_login_done_and_final_observation_keep_query_unproved', 'pending_login_preserves_original_transition_deadline', 'actual_query_loading_page_has_date_strip_but_no_complete_card', 'same_target_query_proof_with_empty_cards_waits_without_requery_back', 'complete_cards_after_loading_can_complete_without_a_second_query', 'loading_without_same_task_query_proof_keeps_original_back_requirement', 'non_target_query_then_target_result_date_still_requires_target_form_query', 'target_query_with_wrong_current_result_date_keeps_date_navigation', 'stale_undispatched_query_never_becomes_target_loading_proof', 'complete_cards_without_query_proof_remain_unverified', 'loading_then_login_has_only_bounded_return_without_result', 'login_revokes_previously_ready_flight_cards', 'incomplete_loading_observation_never_receives_result_or_navigation', 'sms_public_structure_is_recognized_without_prior_query_or_account_action', 'sms_disabled_code_button_is_an_observed_fact_never_an_action', 'sms_required_ids_field_types_and_account_independent_return_are_exact', 'sms_duplicate_foreign_and_unusable_anchors_are_not_filtered_away', 'sms_container_geometry_selection_and_mixed_layouts_are_rejected', 'sms_complete_owned_application_observation_remains_required', 'sms_query_result_chain_grants_only_exact_empty_label_return_resource', 'sms_calendar_cache_pending_and_stale_query_cannot_grant_return', 'sms_missing_ambiguous_or_changed_return_has_no_back_fallback', 'sms_resource_whitelist_requires_original_phase_and_purpose', 'sms_new_same_app_window_rebuilds_domain_without_reusing_old_node', 'sms_login_account_consent_registration_and_success_remain_unavailable', 'sms_stale_return_spends_same_once_budget_across_login_variants', 'sms_return_needs_new_same_query_results_and_original_deadline', 'sms_installed_identity_and_retired_session_checks_still_run', 'sms_profile_full_uid_and_current_owned_window_remain_required']
CTRIP_LOGIN_LOADING_FIXTURES=[{'path': 'fixtures/ctrip-login-r18-redacted.json', 'bytes': 25173, 'sha256': 'ef4fd9367820cf0c87b7b805890abe58cd0a5d972a3dd235e4a60c64639d878a'}, {'path': 'fixtures/ctrip-loading-r18.json', 'bytes': 52345, 'sha256': 'e58b11da5ce3750ae074bb6a8a818e27e347cb66feca5b7414c552c5220f3e82'}]
EXPECTED_CTRIP_LOGIN_EXIT_NAMES=["observed_return_after_actual_query_is_one_model_only_click","login_without_actual_query_result_chain_has_no_return","calendar_year_without_query_has_no_return","cached_result_without_query_cannot_authorize_return","dispatched_query_with_unresolved_result_has_no_return","stale_query_never_authorizes_login_return","credentials_agreement_registration_system_back_and_success_remain_denied","account_identifier_never_enters_return_projection","missing_return_control_is_not_replaced_by_system_back","duplicate_or_foreign_duplicate_return_is_ambiguous","return_identity_text_description_class_package_are_exact","return_enabled_clickable_noneditable_nonpassword_nonscroll_are_required","return_selection_and_scroll_directions_are_exact","return_tree_scope_order_and_geometry_are_required","incomplete_truncated_or_nonapplication_login_has_no_return","model_must_name_exact_current_observation_and_label","installed_identity_is_rechecked_before_return_proposal","retired_task_cannot_dispatch_return","foreign_owner_target_and_generation_cannot_rebind_return","stale_undispatched_return_consumes_the_single_proposal","unknown_outcome_preserves_inflight_and_never_retries","rejected_or_stale_dispatched_return_invalidates_session","same_login_after_return_remains_blocked_without_second_click","return_only_closes_on_same_proved_query_date_and_owner","wrong_date_result_after_return_stays_pending_and_unverified","form_home_and_unknown_return_destinations_do_not_close_query_chain","original_fifteen_second_transition_deadline_is_not_renewed","later_login_after_successful_return_cannot_get_a_second_exit","original_target_query_and_complete_cards_can_still_complete_after_return","successful_return_with_unknown_cleanup_never_becomes_success","partial_done_and_return_navigation_never_complete_wrong_date","calendar_prompt_keeps_same_back_only_tools_and_does_not_choose_date","profile_full_uid_and_owned_window_are_retained_for_return","profile_missing_window_or_other_user_proof_cannot_grant_return","profile_parent_uid_remapping_and_expired_window_are_refused","profile_leaf_parent_or_token_replacement_cannot_prove_return"]
EXPECTED_CTRIP_SMS_LOGIN_NAMES=["actual_19_node_sms_login_is_recognized_without_query_or_action","proved_query_grants_only_exact_unlabelled_sms_return","empty_resource_pair_survives_actual_grammar_without_inferred_label","calendar_or_cached_result_without_actual_query_has_no_sms_return","sms_credentials_registration_agreement_other_controls_back_and_success_remain_denied","sms_required_anchors_disabled_otp_and_variant_are_exact","sms_anchor_scope_selection_and_geometry_are_observed","missing_duplicate_or_foreign_sms_return_has_no_fallback","sms_return_resource_label_class_package_scope_and_geometry_are_exact","sms_return_enabled_clickable_noneditable_and_selection_are_exact","incomplete_nonapplication_or_mixed_business_sms_frame_has_no_return","sms_model_must_name_current_observation_and_actual_empty_label","sms_installed_identity_retirement_owner_target_and_generation_still_bind","sms_stale_and_unknown_outcomes_never_enable_second_return","sms_return_only_preserves_same_query_and_never_proves_wrong_date","sms_success_still_needs_original_target_query_cards_and_cleanup","sms_profile_full_uid_and_current_owned_window_remain_required","sms_phone_field_never_enters_return_projection"]
CTRIP_SMS_LOGIN_FIXTURE={'path':'fixtures/ctrip-sms-login-r18.json','bytes':33758,'sha256':'c2aa485a10fd22e9c7c3a48b08e246313d31232e91d40fbf29f1779b0edca2b7'}
EXPECTED_CTRIP_DATE_RESERVATION_NAMES=["actual_stale_24_then_sms_return_reoffers_24_only_after_fresh_observation","date_release_proof_is_navigation_only_durable_and_keeps_budget","released_date_refuses_same_observation_old_capture_and_old_model_run","missing_or_legacy_boolean_receipt_never_releases_date","effect_entry_return_api_acceptance_or_undrained_receipt_never_releases","foreign_task_model_observation_authorization_window_display_generation_never_releases","receipt_clock_proof_and_guardless_date_proposal_are_required","accepted_dispatched_or_nonstale_outcome_never_releases_date","wrong_action_identity_and_unknown_outcome_keep_original_inflight","journal_failure_cannot_release_or_authorize_a_retry","date_release_does_not_release_one_shot_sms_return","fresh_date_retry_still_rechecks_installed_app_and_exact_node","released_pre_effect_attempts_still_exhaust_original_twenty_action_budget"]
EXPECTED_XIAOMI_HINT_WIDTH_NAMES=['actual_step_01_hint_width_pair_preserves_same_search_icon', 'actual_step_02_hint_width_pair_preserves_same_search_icon', 'actual_step_03_hint_width_pair_preserves_same_search_icon', 'fixture_reference_reconstruction_matches_original_actual_bytes', 'literal_change_without_width_change_keeps_existing_icon_behavior', 'same_literal_right_edge_resize_remains_contained_and_noninteractive', 'term_left_edge_change_is_refused_with_valid_recomputed_references', 'term_top_edge_change_is_refused_with_valid_recomputed_references', 'term_bottom_edge_change_is_refused_with_valid_recomputed_references', 'term_right_edge_outside_hint_is_refused', 'zero_width_term_is_refused', 'inverted_width_term_is_refused', 'fixed_hint_right_edge_change_is_refused', 'fixed_entry_right_edge_change_is_refused', 'search_icon_bounds_change_is_refused', 'search_icon_overlapping_entry_is_refused', 'actual_root_bounds_change_is_refused', 'actual_parent_facts_change_is_refused', 'term_clickable_capability_is_refused', 'term_action_click_capability_is_refused', 'term_editable_capability_is_refused', 'term_scrollable_capability_is_refused', 'term_focused_capability_is_refused', 'term_password_capability_is_refused', 'term_selected_capability_is_refused', 'term_checkable_capability_is_refused', 'term_checked_capability_is_refused', 'disabled_term_is_refused', 'hidden_term_is_refused', 'hint_click_capability_is_refused', 'term_input_binding_change_is_refused', 'term_scroll_action_metadata_change_is_refused', 'term_ime_action_metadata_change_is_refused', 'term_class_or_resource_change_is_refused', 'hint_description_must_match_same_actual_term', 'forged_full_reference_or_projected_label_is_refused', 'purchase_or_results_role_change_is_refused', 'SEARCH_same_resource_entry_compares_complete_actual_refs_without_dispatch_authority', 'duplicate_search_icon_role_is_refused', 'foreign_node_package_or_window_is_refused', 'multiwindow_metadata_or_unknown_window_census_is_refused', 'display_or_rotation_or_IME_change_is_refused', 'task_owner_authorization_installation_and_generation_remain_exact', 'missing_child_or_incomplete_census_is_refused', 'original_action_deadline_and_observation_age_are_not_extended']
XIAOMI_HINT_WIDTH_FIXTURES=[{'path': 'fixtures/xiaomi-search-hint-width-r18/step-01-action.json', 'bytes': 210350, 'sha256': '2f189b831adbf1c43c313646138b3d7830f185bfbdd159225a595671c4362f90'}, {'path': 'fixtures/xiaomi-search-hint-width-r18/step-02-action.json', 'bytes': 210292, 'sha256': '5f7c0c72963ac9153bd9f635318bb26d8c062862dad60cd63bd485a604f738dc'}, {'path': 'fixtures/xiaomi-search-hint-width-r18/step-03-action.json', 'bytes': 210470, 'sha256': '2aa2286d6aa1f8e5204c8c8c71e336b43f4c867dd9707cfc2be61778f7be0228'}]
EXPECTED_XIAOMI_FRAME_LAYOUT_TOOLBAR_NAMES=['actual_complete_7_node_frame_grants_only_original_query_field', 'actual_complete_56_node_frame_grants_only_original_query_field', 'actual_complete_67_node_frame_grants_only_original_query_field', 'original_empty_input_label_and_real_two_TextView_sources_are_preserved', 'synthetic_exact_owner_readback_offers_only_right_normal_search', 'different_or_case_changed_existing_query_is_replaced_only_by_owner_literal', 'field_parent_class_must_be_the_observed_FrameLayout', 'field_slot_is_exact_and_does_not_use_other_editable_positions', 'same_looking_toolbar_at_another_parent_path_is_not_admitted', 'query_field_clickable_capability_is_bound', 'query_field_editable_capability_is_bound', 'query_field_enabled_capability_is_bound', 'query_field_scrollable_capability_is_bound', 'query_field_password_capability_is_bound', 'query_field_class_is_exact', 'query_field_resource_is_not_inferred_from_another_control', 'multiple_editable_query_fields_are_refused', 'missing_0_0_button_is_not_reconstructed', 'missing_0_0_real_label_does_not_use_derived_text', 'nonclickable_0_0_button_is_not_promoted', 'foreign_parent_of_0_0_button_is_refused', 'interactive_0_0_TextView_label_is_refused', 'nonliteral_0_0_label_is_refused', 'missing_0_4_button_is_not_reconstructed', 'missing_0_4_real_label_does_not_use_derived_text', 'nonclickable_0_4_button_is_not_promoted', 'foreign_parent_of_0_4_button_is_refused', 'interactive_0_4_TextView_label_is_refused', 'nonliteral_0_4_label_is_refused', 'normal_button_slot_cannot_fall_back_to_legacy_index', 'normal_label_must_be_the_observed_direct_child_zero', 'normal_label_must_be_within_its_real_clickable_parent', 'normal_and_mode_toggle_geometry_cannot_be_swapped', 'normal_button_must_cover_the_observed_input_right_edge', 'toolbar_buttons_must_share_the_observed_vertical_row', 'unknown_selection_0_1_is_refused', 'checked_or_selected_0_1_is_refused', 'scroll_action_0_1_is_refused', 'unknown_selection_0_0_is_refused', 'checked_or_selected_0_0_is_refused', 'scroll_action_0_0_is_refused', 'unknown_selection_0_4_is_refused', 'checked_or_selected_0_4_is_refused', 'scroll_action_0_4_is_refused', 'unknown_selection_0_0_0_is_refused', 'checked_or_selected_0_0_0_is_refused', 'scroll_action_0_0_0_is_refused', 'unknown_selection_0_4_0_is_refused', 'checked_or_selected_0_4_0_is_refused', 'scroll_action_0_4_0_is_refused', 'extra_same_toolbar_search_label_is_ambiguous', 'foreign_node_package_cannot_borrow_toolbar', 'truncated_frame_grants_no_toolbar_action', 'incomplete_collection_grants_no_toolbar_action', 'unobserved_window_metadata_grants_no_toolbar_action', 'nonapplication_window_grants_no_toolbar_action', 'main_display_is_never_a_native_background_frame', 'a_different_immutable_owner_cannot_reuse_the_same_frame']
EXPECTED_XIAOMI_FILLED_TOOLBAR_NAMES=['actual_empty_frame_and_sealed_history_still_offer_only_exact_query', 'actual_filled_frame_and_sealed_AX_offer_only_normal_search_n2', 'actual_filled_controls_preserve_literal_sources_and_exclude_mode_back_and_card', 'actual_first_input_rejection_keeps_complete_census_guard', 'filled_slot_rejects_nonexact_query_empty', 'filled_slot_rejects_nonexact_query_6a929d80', 'filled_slot_rejects_nonexact_query_5bc260c2', 'filled_slot_rejects_nonexact_query_882ed2ac', 'filled_slot_rejects_nonexact_query_8f9fa15c', 'filled_and_old_normal_slots_together_are_ambiguous', 'mode_and_normal_geometry_cannot_be_swapped', 'blank_back_slot_is_never_normal_search_fallback', 'right_control_with_nonliteral_label_is_refused', 'missing_normal_TextView_does_not_use_derived_label', 'normal_label_wrong_child_slot_is_refused', 'normal_label_outside_real_parent_is_refused', 'normal_search_below_toolbar_is_refused', 'normal_search_not_covering_query_edge_is_refused', 'normal_search_disabled_is_refused', 'normal_search_nonclickable_is_refused', 'normal_search_scroll_capability_is_refused', 'normal_search_unknown_selection_is_refused', 'mode_toggle_selected_is_refused', 'normal_literal_label_interactive_is_refused', 'foreign_package_cannot_borrow_actual_toolbar', 'foreign_parent_cannot_borrow_actual_toolbar', 'second_editable_field_is_refused', 'incomplete_collection_is_refused', 'truncated_collection_is_refused', 'unknown_window_metadata_is_refused', 'nonapplication_window_is_refused', 'main_display_cannot_replace_actual_profile_display', 'cover_display_cannot_replace_actual_profile_display', 'different_window_cannot_reuse_original_AX_capture', 'different_generation_cannot_reuse_original_AX_capture', 'different_immutable_owner_cannot_reuse_actual_frame']
EXPECTED_XIAOMI_QUERY_RESERVATION_NAMES=['actual_e7ef24_unentered_stale_remains_historical_failure', 'actual_unentered_stale_releases_only_query_reservation_after_durable_outcome', 'fresh_actual_frame_restores_search_target_and_requires_new_model_decision', 'old_model_run_remains_consumed_after_fresh_frame', 'boolean_only_outcome_cannot_release_xiaomi_query', 'expired_action_cannot_release_xiaomi_query', 'outcome_journal_failure_keeps_inflight_barrier', 'fresh_frame_installation_mismatch_is_still_refused', 'session_retirement_still_stops_new_observation', 'foreign_task_id_cannot_release', 'foreign_model_run_id_cannot_release', 'foreign_observation_id_cannot_release', 'foreign_authorization_sha256_cannot_release', 'foreign_background_generation_cannot_release', 'foreign_display_id_cannot_release', 'foreign_window_id_cannot_release', 'main_display_cannot_release', 'cover_display_cannot_release', 'entered_effect_cannot_release', 'returned_effect_cannot_release', 'accepted_api_cannot_release', 'missing_api_state_cannot_release', 'undrained_worker_cannot_release', 'unpublished_callback_cannot_release', 'retired_authority_cannot_release', 'retired_action_cannot_release', 'automatic_redispatch_cannot_release', 'foreign_guard_cannot_release', 'invalid_operation_id_cannot_release', 'too_long_original_deadline_cannot_release', 'drain_after_outcome_cannot_release']
def sha(raw):return hashlib.sha256(raw).hexdigest()
def require(ok,why):
    if not ok:raise RuntimeError(why)
def load(path,name):
    spec=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
def write(path,raw):
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open("xb") as stream:stream.write(raw)
def inventory(source):
    out={}
    for p in sorted(source.rglob("*")):
        require(not p.is_symlink(),"source symlink refused")
        if p.is_file() and "__pycache__" not in p.parts:
            raw=p.read_bytes();out[str(p.relative_to(source))]={"bytes":len(raw),"sha256":sha(raw),"mode":p.stat().st_mode&0o777}
    return out

def calendar_legacy_closure(source, service_port):
    """Actual pure calendar dependencies; opaque lifecycle/model types always refuse."""
    actual_names = (
        "NativeCalendarDateEnvelope", "NativeCalendarDateIntent", "NativeCalendarDateProtocol", "NativeCalendarDateProjection",
        "LocalInference", "LocalRuntimeConfig", "ModelProfile", "MobiMindContract", "MobiMindPins",
        "MobiMindPrivateFiles", "UiVenusInputContract", "UiVenusPins")
    source_paths = [source / ("src/org/trillionnium/hepta/local/" + name + ".java") for name in actual_names]
    before = service_port.read_text()
    if not before.endswith("}") or any("class " + name in before for name in (
            "CalendarFreshObservation", "CalendarActionResult", "CalendarSelectionObservation", "NativeSearchFinalCensusResampleProof")):
        raise RuntimeError("one original Service port without calendar authority required")
    input_port = '    /** Type-only old host boundary: no private action attempt can be constructed. */\n    static final class CalendarInputAttempt {\n        final String operationId=null;\n        final long queuedElapsed=-1;\n        private CalendarInputAttempt(){throw new UnsupportedOperationException("No calendar input authority in legacy fixture");}\n        void requirePermitProducer(NativeAppSession.CalendarPermit actual,boolean entered){\n            throw new UnsupportedOperationException("No calendar input authority in legacy fixture");\n        }\n        java.util.Map<String,Object> executionBeforeInput(){\n            throw new UnsupportedOperationException("No calendar input authority in legacy fixture");\n        }\n        java.util.Map<String,Object> beginBrokerCall(BackgroundSession actual,Cancellation original)throws Exception{\n            throw new UnsupportedOperationException("No calendar input authority in legacy fixture");\n        }\n        void requireBeforeSend(BackgroundSession actual,Cancellation original){\n            throw new UnsupportedOperationException("No calendar input authority in legacy fixture");\n        }\n    }\n'
    inherited_input = "class CalendarInputAttempt" in before
    if inherited_input and before.count(input_port) != 1:
        raise RuntimeError("unknown shared CalendarInputAttempt port")
    calendar_types = """
    static final class NativeSearchFinalCensusResampleProof {
        private NativeSearchFinalCensusResampleProof(){throw new AssertionError("actual final-census producer unavailable in this pure gate");}
        void consume(NativeSearchSession.Attempt attempt,NativeSearchRole role,long now){throw new AssertionError("no final-census replacement authority");}
    }
    public static final class CalendarFreshObservation {
        private CalendarFreshObservation(){throw new AssertionError("calendar publication is outside this legacy fixture");}
        void requireBound(NativeAppSession.CalendarFreshRead read)throws Exception{throw new AssertionError("no calendar publication authority");}
        NativeCalendarDateEnvelope readEnvelope(NativeAppSession.CalendarFreshRead read)throws Exception{throw new AssertionError("no calendar publication authority");}
        java.util.Map<String,Object> evidence(){throw new AssertionError("no calendar publication evidence");}
        PhoneObservation observationFor(LocalTaskController controller,NativeAppSession.CalendarFreshRead read)throws Exception{throw new AssertionError("no calendar publication authority");}
        PhoneObservation observationForAction(HeptaAccessibilityService actual,LocalTaskController controller,NativeAppSession.CalendarFreshRead read){throw new AssertionError("no calendar action authority");}
        void requireActionCurrentPure(HeptaAccessibilityService actual,LocalTaskController controller,NativeAppSession.CalendarFreshRead read){throw new AssertionError("no calendar action authority");}
        void requireActionIssuer(HeptaAccessibilityService actual,LocalTaskController controller,NativeAppSession.CalendarFreshRead read){throw new AssertionError("no calendar action authority");}
        void retireInputTracking(){throw new AssertionError("no calendar tracker in legacy fixture");}
        void requireRecordedOriginal(NativeAppSession.CalendarFreshRead read)throws Exception{throw new AssertionError("no calendar original publication");}
    }
    public static final class CalendarActionResult {
        final long confirmedElapsed=-1L;
        private CalendarActionResult(){throw new AssertionError("calendar result is outside this legacy fixture");}
        void requireSuccessfulOriginal(NativeAppSession.CalendarPermit permit,CalendarInputAttempt input){throw new AssertionError("no calendar result authority");}
        java.util.Map<String,Object> evidence()throws Exception{throw new AssertionError("no calendar result evidence");}
    }
    public static final class CalendarSelectionObservation {
        final CalendarActionResult result=null;
        final NativeAppEvidence.Frame frame=null;
        private CalendarSelectionObservation(){throw new AssertionError("calendar selection is outside this legacy fixture");}
        void requireBound(NativeAppSession.CalendarPermit permit)throws Exception{throw new AssertionError("no calendar selection authority");}
        java.util.Map<String,Object> evidence(){throw new AssertionError("no calendar selection evidence");}
    }
    void registerNativeCalendarInputTracking(NativeAppSession.CalendarFreshRead read,CalendarFreshObservation proof){throw new AssertionError("no calendar tracker in legacy fixture");}
    void retireNativeCalendarInputTracking(NativeAppSession.CalendarFreshRead read){throw new AssertionError("no calendar tracker in legacy fixture");}
"""
    extension = calendar_types + ("" if inherited_input else input_port)
    after = before[:-1] + extension + "}"
    if after.replace(extension, "", 1) != before:
        raise RuntimeError("calendar port changed the original Service body")
    service_port.write_text(after)
    model_port = """package org.trillionnium.hepta.local;
final class VlmInferenceAdapter implements LocalInference {
    private VlmInferenceAdapter(){throw new AssertionError("visual model is outside this legacy fixture");}
    public LocalRuntimeConfig configuration(){throw new AssertionError("no visual model configuration");}
    public Handle generate(String prompt,String system,java.io.File image,DecisionGrammar grammar,int tokens,long timeout,Callback callback){throw new AssertionError("no visual model execution");}
    interface AcceptedRequestCallback extends LocalInference.Callback {void onAcceptedRequest(AcceptedRequest proof);}
    public final class AcceptedRequest {
        private AcceptedRequest(){throw new AssertionError("no accepted visual request in legacy fixture");}
        public String requestId(){throw new AssertionError("no accepted visual request");}
        public String rawText(){throw new AssertionError("no accepted visual request");}
        public void requireBound(LocalInference engine,CurrentFrame frame,DecisionGrammar grammar)throws Exception{throw new AssertionError("no accepted visual request authority");}
        public java.util.Map<String,Object> evidence(){throw new AssertionError("no accepted visual request evidence");}
    }
}
"""
    runtime_port = """package org.trillionnium.hepta.local;
final class RuntimeInferenceAdapter implements LocalInference {
    private RuntimeInferenceAdapter(){throw new AssertionError("runtime router is outside this legacy fixture");}
    public LocalRuntimeConfig configuration(){throw new AssertionError("no runtime configuration authority");}
    public Handle generate(String prompt,String system,java.io.File image,DecisionGrammar grammar,int tokens,long timeout,Callback callback){throw new AssertionError("no runtime model execution");}
    final class CalendarModelBinding {
        private CalendarModelBinding(){throw new AssertionError("no runtime calendar binding in legacy fixture");}
        VlmInferenceAdapter requireCurrent(String taskId,LocalRuntimeConfig config){throw new AssertionError("no runtime calendar producer authority");}
    }
    synchronized CalendarModelBinding bindCalendarModel(String taskId,LocalRuntimeConfig config){throw new AssertionError("no runtime calendar binding authority");}
}
"""
    controller_port = """package org.trillionnium.hepta.local;
final class LocalTaskController {
    private LocalTaskController(){throw new AssertionError("calendar controller is outside this legacy fixture");}
}
"""
    generated = []
    for name, text in (("VlmInferenceAdapter.java", model_port), ("LocalTaskController.java", controller_port), ("RuntimeInferenceAdapter.java", runtime_port)):
        path = service_port.parent / name
        with path.open("x", encoding="utf-8") as f:
            f.write(text)
        generated.append(path)
    def pin(path):
        raw = path.read_bytes()
        return dict(path=str(path), bytes=len(raw), sha256=sha(raw))
    record = dict(schema="hepta.calendar-legacy-type-boundary.v1",
        original_service_sha256=sha(before.encode()), calendar_extension_service_sha256=sha(after.encode()),
        service_extension_sha256=sha(extension.encode()), original_service_bytes_reversible=True,
        inherited_shared_input_port=inherited_input, shared_input_port_sha256=sha(input_port.encode()),
        actual_pure_sources=[pin(p) for p in source_paths], refusing_ports=[pin(p) for p in generated],
        all_new_proof_constructors_private_and_throwing=True, all_new_authority_methods_throw=True,
        accepted_request_minted=False, calendar_permit_minted=False, input_attempt_minted=False,
        actual_calendar_behavior_tested=False, phone_actions=0, model_executed=False)
    return source_paths + generated, record


def main():
    ap=argparse.ArgumentParser();ap.add_argument("--source",required=True,type=Path);ap.add_argument("--output",required=True,type=Path)
    ap.add_argument("--java-home",required=True,type=Path);ap.add_argument("--json-jar",required=True,type=Path)
    args=ap.parse_args();source=args.source.resolve();out=args.output.resolve();jdk=args.java_home.resolve();jar=args.json_jar.resolve()
    require(source.is_dir() and not out.exists() and source not in out.parents,"fresh output outside source required")
    require(jar.is_file() and jar.stat().st_size==78332 and sha(jar.read_bytes())==JSON_SHA256,"fixed org.json dependency differs")
    for name in ("java","javac"):require((jdk/"bin"/name).is_file(),"full existing JDK required")
    before=inventory(source);out.mkdir(parents=True,mode=0o700)
    tools={str(p):sha(p.read_bytes()) for p in (jdk/"bin/java",jdk/"bin/javac",jdk/"lib/modules",jar)}
    env=dict(os.environ);env["PATH"]=str(jdk/"bin")+":"+env.get("PATH","");env["PYTHONDONTWRITEBYTECODE"]="1"
    for key in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH"):env.pop(key,None)
    report={"schema":"hepta.native-app-provider-host-gate.v1","all_pass":False,"inputs_before":before,"tools_before":tools,"stages":[],
        "phone_operations":0,"android_runtime":False,"model_executed":False,"business_verified":False,
        "boundary":"Actual full pure production classes; original manual XML; Android APIs/NodeRef/Frame/installed/task/worker and model callbacks remain explicit host fixtures."}
    def run(name,argv,timeout=120):
        t=time.monotonic();r=subprocess.run(list(map(str,argv)),cwd=out,env=env,capture_output=True,timeout=timeout)
        write(out/(name+".stdout"),r.stdout);write(out/(name+".stderr"),r.stderr)
        report["stages"].append({"name":name,"argv":list(map(str,argv)),"exit_code":r.returncode,"seconds":time.monotonic()-t,
            "stdout_sha256":sha(r.stdout),"stderr_sha256":sha(r.stderr)})
        if r.returncode:print(r.stdout.decode("utf-8","replace")[-12000:]);print(r.stderr.decode("utf-8","replace")[-16000:])
        require(r.returncode==0,"actual stage failed: "+name)
    try:
        own=source/"tests/native-app-provider";fixture_manifest=own/"FIXTURES.json";fixtures=json.loads(fixture_manifest.read_text())
        cold=own/RESOURCE_FIXTURE["path"];require(cold.stat().st_size==RESOURCE_FIXTURE["bytes"] and sha(cold.read_bytes())==RESOURCE_FIXTURE["sha256"],"six actual native grid records changed")
        for row in CTRIP_LOGIN_LOADING_FIXTURES:
            original=own/row["path"];require(original.stat().st_size==row["bytes"] and sha(original.read_bytes())==row["sha256"],"actual/redacted Ctrip fixture identity differs")
        report["ctrip_login_loading_fixtures"]=CTRIP_LOGIN_LOADING_FIXTURES
        sms_source=own/CTRIP_SMS_LOGIN_FIXTURE["path"]
        require(sms_source.stat().st_size==CTRIP_SMS_LOGIN_FIXTURE["bytes"] and sha(sms_source.read_bytes())==CTRIP_SMS_LOGIN_FIXTURE["sha256"],"actual 19-node SMS login record differs")
        sms_provenance=json.loads((own/"fixtures/ctrip-sms-login-r18-provenance.json").read_text())
        require(all(sms_provenance.get(k)==v for k,v in CTRIP_SMS_LOGIN_FIXTURE.items()) and sms_provenance.get("source_bytes_modified") is False and sms_provenance.get("source_retained_nodes")==19,"SMS source provenance differs")
        report["ctrip_sms_login_fixture"]=sms_provenance
        date_originals=own/"fixtures/ctrip-date-reservation-r18";date_provenance=json.loads((date_originals/"PROVENANCE.json").read_text())
        require(date_provenance.get("source_stale_dispatched") is False and date_provenance.get("source_effect_entered") is False and date_provenance.get("source_task_business_verified") is False and len(date_provenance.get("files",[]))==5,"date reservation source boundary differs")
        for row in date_provenance["files"]:
            actual=date_originals/row["path"];require(actual.stat().st_size==row["bytes"] and sha(actual.read_bytes())==row["sha256"] and row.get("source_bytes_modified") is False,"actual date reservation record changed")
        require(date_provenance.get("sms_fixture_sha256")==CTRIP_SMS_LOGIN_FIXTURE["sha256"],"same actual SMS graph required")
        report["ctrip_date_reservation_fixture"]=date_provenance
        for row in XIAOMI_HINT_WIDTH_FIXTURES:
            original=own/row["path"];require(original.stat().st_size==row["bytes"] and sha(original.read_bytes())==row["sha256"],"actual complete Xiaomi census pair differs")
        report["xiaomi_hint_width_fixtures"]=XIAOMI_HINT_WIDTH_FIXTURES
        expected=set()
        for row in fixtures["files"]:
            leaf=own/row["path"];require(leaf.is_file() and len(leaf.read_bytes())==row["bytes"] and sha(leaf.read_bytes())==row["sha256"],"original XML differs: "+row["path"])
            require(row["path"] not in expected and row["original_root_setup"] is True and row["model_executed"] is False,"fixture provenance differs");expected.add(row["path"])
        require(len(expected)==12,"eleven actual Ctrip and one actual Xiaomi fixture records required")
        modal_test=source/"tests/native-xiaomi-image-modal"
        modal_fixture=load(modal_test/"run_host.py","native_image_modal_original_fixture").fixture(modal_test)
        calendar_test=source/"tests/native-ctrip-calendar"
        calendar_provenance=calendar_test/"fixtures/PROVENANCE.json";calendar_originals=json.loads(calendar_provenance.read_text())
        require(calendar_originals.get("bound_background_frame_actual") is False and calendar_originals.get("fixtures_new_android_task_performed") is False and calendar_originals.get("price_or_day_coordinates_authorized") is False,"calendar fixture boundary differs")
        require(len(calendar_originals["files"])==3,"three original calendar/form/background records required")
        for row in calendar_originals["files"]:
            original=calendar_test/row["path"];require(original.stat().st_size==row["bytes"] and sha(original.read_bytes())==row["sha256"] and row["source_bytes_modified"] is False,"actual calendar original changed")
        query=load(source/"tests/web-flight/run_query_host_tests.py","native_provider_query_closure")
        bg=load(source/"tests/background-session/prepare_fixture.py","native_provider_background_fixture")
        bgfiles,bgrecord=bg.prepare(source,out/"platform-fixture")
        # Keep actual BackgroundSession + FilesRoot. Platform transport/syscalls are
        # the retained host fixture. This test does not execute terminal projection.
        bgfiles=[p for p in bgfiles if not (p.parent.name=="json" and p.parent.parent.name=="org") and "terminal" not in p.parts]
        # The retained provider cases do not construct a new search Session or
        # dispatch its intent.  Its signature needs only an unconstructible
        # outcome and loading-read-retry proof types here; both constructors
        # always throw. No accepting action/authorization fixture is added.
        service_port=out/"platform-fixture/org/trillionnium/hepta/local/HeptaAccessibilityService.java"
        calendar_paths,calendar_boundary=calendar_legacy_closure(source,service_port)
        report["native_calendar_legacy_type_boundary"]=calendar_boundary
        service_before=service_port.read_bytes()
        service_text=service_before.decode("utf-8")
        require(bgfiles.count(service_port)==1 and service_text.endswith("}")
                and "class ActionOutcome" not in service_text and "class NativeSearchReadRetryProof" not in service_text and "class NativeSearchNoEffectReplanProof" not in service_text and "class NativeSearchSamplingExhaustionProof" not in service_text,
                "one original Service type port required")
        outcome_port="""    public static final class ActionOutcome {
        public final boolean accepted=false,dispatched=false,stale=true;
        public final String detail=null;
        public final org.json.JSONObject taskAuthorization=null,actionExecution=null;
        private ActionOutcome(){throw new AssertionError("native search dispatch is outside the legacy provider fixture");}
    }
    public static final class NativeSearchReadRetryProof {
        private NativeSearchReadRetryProof(){throw new AssertionError("native loading read retry is outside the legacy provider fixture");}
    }
    public static final class NativeSearchSamplingExhaustionProof {
        private NativeSearchSamplingExhaustionProof(){throw new AssertionError("native sampling successor is outside this legacy fixture");}
        public void close(){throw new AssertionError("no sampling successor authority in this legacy fixture");}
    }
    public static final class NativeSearchNoEffectReplanProof {
        private NativeSearchNoEffectReplanProof(){throw new AssertionError("native search no-effect successor is outside this legacy fixture");}
        public void requireOriginal(NativeSearchSession session,NativeSearchSession.Attempt attempt,long now,boolean live){throw new AssertionError("no successor authority in this legacy fixture");}
        public void requireOutcome(ActionOutcome outcome){throw new AssertionError("no successor authority in this legacy fixture");}
        public void requirePublishedPlanning(NativeSearchSession session,NativeSearchPlanning planning){throw new AssertionError("no successor authority in this legacy fixture");}
        public java.util.Map<String,Object> evidence(){throw new AssertionError("no successor evidence in this legacy fixture");}
    }"""
        service_after=(service_text[:-1]+chr(10)+outcome_port+chr(10)+"}").encode("utf-8")
        require(service_after.decode("utf-8").replace(chr(10)+outcome_port+chr(10),"",1)==service_text,
                "original Service port changed outside the refusing type boundary")
        service_port.write_bytes(service_after)
        report["native_search_legacy_type_boundary"]={"schema":"hepta.native-search-legacy-type-boundary.v1",
            "generated_service":str(service_port),"original_service_sha256":sha(service_before),
            "compiled_service_sha256":sha(service_after),"type_block_sha256":sha(outcome_port.encode("utf-8")),
            "original_service_bytes_reversible":True,"constructor_always_throws":True,
            "accepted_and_dispatched_always_false":True,"authority_and_execution_always_null":True,
            "new_search_path_executed":False,"loading_read_retry_proof_constructor_always_throws":True,
            "loading_read_retry_proof_minted":False, "no_effect_successor_proof_constructor_and_methods_always_throw":True, "no_effect_successor_proof_minted":False,"phone_operations":0}
        paths=[source/p for p in query.PURE_PATHS if p!="tests/web-flight/WebFlightQueryHostTest.java" and p!="tests/native-app/legacy-boundary/NativeAppSession.java"]+bgfiles
        paths += [source/("src/org/trillionnium/hepta/local/"+name+".java") for name in EXTRA_SOURCES]
        paths += [source/"tests/native-app-fixtures/NativeXmlFixture.java",own/"NativeAppProviderHostTest.java",own/"NativeAppObservationHostTest.java",own/"NativeResourceHomeHostTest.java"]
        paths += [modal_test/"ActualXiaomiImageModalFixture.java",modal_test/"NativeXiaomiImageModalHostTest.java",own/"NativeXiaomiModalSessionHostTest.java"]
        paths += [calendar_test/"NativeCtripCalendarHostTest.java",own/"NativeCtripLoginLoadingHostTest.java",own/"NativeCtripLoginExitHostTest.java",own/"NativeCtripSmsLoginHostTest.java",own/"NativeCtripDateReservationHostTest.java",own/"NativeXiaomiSearchHintWidthHostTest.java",own/"NativeXiaomiFrameLayoutToolbarHostTest.java",own/"NativeXiaomiFilledToolbarHostTest.java",own/"NativeXiaomiQueryReservationHostTest.java"]
        actual_calendar_files={p.name for p in calendar_paths if source in p.parents}
        paths=[p for p in paths if not (p.parent==service_port.parent and (p.name in actual_calendar_files or p.name=="NativeAppSession.java"))]
        paths += calendar_paths
        paths=list(dict.fromkeys(p.resolve() for p in paths))
        for p in paths:require(p.is_file(),"actual compile input absent: "+str(p))
        report["compile_inputs"]=[{"path":str(p),"bytes":len(p.read_bytes()),"sha256":sha(p.read_bytes())} for p in paths]
        write(out/"BOUNDARIES.json",(json.dumps({"schema":"hepta.native-app-provider-host-boundaries.v1","background_fixture":bgrecord,"image_modal_original_projection":modal_fixture,"calendar_provenance_sha256":sha(calendar_provenance.read_bytes()),"calendar_foreground_XML_not_actual_background_frame":True,"fixture_manifest_sha256":sha(fixture_manifest.read_bytes()),"model_executed":False,"android_runtime":False},indent=2)+"\n").encode())
        classes=out/"classes";classes.mkdir()
        run("compile",[jdk/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-Xlint:all,-options","-Werror","-classpath",jar,"-d",classes,*paths])
        run("provider-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeAppProviderHostTest",own/"fixtures",out/"PROVIDER-CASES.json"])
        cases=json.loads((out/"PROVIDER-CASES.json").read_text())
        require(cases.get("schema")=="hepta.native-app-provider-host.v1" and cases.get("all_pass") is True,"typed cases missing")
        require(cases.get("case_names")==EXPECTED_NAMES and cases.get("cases")==len(EXPECTED_NAMES),"full case identity differs")
        require(type(cases.get("assertions")) is int and cases["assertions"]>0,"assertion count missing")
        require(cases.get("phone_operations")==0 and cases.get("model_executed") is False and cases.get("business_verified") is False,"host boundary mislabeled")
        run("observation-domain-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeAppObservationHostTest",own/"fixtures",out/"adapter-private",out/"OBSERVATION-CASES.json"])
        adapter=json.loads((out/"OBSERVATION-CASES.json").read_text())
        require(adapter.get("schema")=="hepta.native-app-observation-domain-host.v1" and adapter.get("all_pass") is True,"typed actual adapter cases missing")
        require(adapter.get("case_names")==EXPECTED_ADAPTER_NAMES and adapter.get("cases")==len(EXPECTED_ADAPTER_NAMES),"actual adapter case identity differs")
        require(type(adapter.get("assertions")) is int and adapter["assertions"]>0 and adapter.get("phone_operations")==0 and adapter.get("business_verified") is False,"adapter host boundary/count missing")
        run("resource-home-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeResourceHomeHostTest",own/RESOURCE_FIXTURE["path"],out/"resource-private",out/"RESOURCE-HOME-CASES.json"])
        resource=json.loads((out/"RESOURCE-HOME-CASES.json").read_text())
        require(resource.get("schema")=="hepta.native-resource-home-host.v1" and resource.get("all_pass") is True,"typed resource home cases missing")
        require(resource.get("case_names")==EXPECTED_RESOURCE_NAMES and resource.get("cases")==len(EXPECTED_RESOURCE_NAMES),"exact resource case identity differs")
        require(type(resource.get("assertions")) is int and resource["assertions"]>0 and resource.get("phone_operations")==0 and resource.get("android_runtime") is False and resource.get("model_executed") is False and resource.get("business_verified") is False,"resource boundary/count differs")
        require((cases["cases"],cases["assertions"],adapter["cases"],adapter["assertions"],resource["cases"],resource["assertions"])==(39,315,12,21,20,29),"retained original 71 cases/365 assertions changed")
        run("image-modal-shape-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeXiaomiImageModalHostTest",out/"IMAGE-MODAL-CASES.json"])
        shape=json.loads((out/"IMAGE-MODAL-CASES.json").read_text())
        require(shape.get("names")==EXPECTED_IMAGE_MODAL_NAMES and shape.get("cases")==29 and shape.get("checks")==244,"complete original-image modal shape case identity differs")
        require(shape.get("host_only") is True and shape.get("business_verified") is False,"pure shape host boundary differs")
        run("xiaomi-modal-session-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeXiaomiModalSessionHostTest",source/"tests/native-xiaomi-product/fixtures",out/"XIAOMI-MODAL-SESSION-CASES.json"])
        modal=json.loads((out/"XIAOMI-MODAL-SESSION-CASES.json").read_text())
        require(modal.get("schema")=="hepta.native-xiaomi-modal-session-host.v1" and modal.get("all_pass") is True,"typed modal Session cases missing")
        require(modal.get("case_names")==EXPECTED_XIAOMI_MODAL_SESSION_NAMES and modal.get("cases")==len(EXPECTED_XIAOMI_MODAL_SESSION_NAMES),"complete modal Session case identity differs")
        require(type(modal.get("assertions")) is int and modal["assertions"]>0 and modal.get("phone_operations")==0 and modal.get("android_runtime") is False and modal.get("model_executed") is False and modal.get("business_verified") is False,"modal Session count/host boundary differs")
        run("ctrip-calendar-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeCtripCalendarHostTest",calendar_test/"fixtures",own/"fixtures",out/"CALENDAR-CASES.json"])
        calendar=json.loads((out/"CALENDAR-CASES.json").read_text())
        require(calendar.get("schema")=="hepta.native-ctrip-calendar-host.v1" and calendar.get("all_pass") is True,"typed calendar cases missing")
        require(calendar.get("case_names")==EXPECTED_CTRIP_CALENDAR_NAMES and calendar.get("cases")==38 and calendar.get("assertions")==157,"calendar exact cases/assertions differ")
        require(calendar.get("phone_operations")==0 and calendar.get("android_runtime") is False and calendar.get("model_executed") is False and calendar.get("business_verified") is False and calendar.get("bound_background_frame_actual") is False and calendar.get("calendar_day_coordinates_authorized") is False,"calendar host boundary differs")
        run("ctrip-login-loading-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeCtripLoginLoadingHostTest",own/"fixtures",out/"CTRIP-LOGIN-LOADING-CASES.json"])
        login_loading=json.loads((out/"CTRIP-LOGIN-LOADING-CASES.json").read_text())
        require(login_loading.get("schema")=="hepta.native-ctrip-login-loading-host.v1" and login_loading.get("all_pass") is True,"typed login/loading cases missing")
        require(login_loading.get("case_names")==EXPECTED_CTRIP_LOGIN_LOADING_NAMES and login_loading.get("cases")==len(EXPECTED_CTRIP_LOGIN_LOADING_NAMES),"complete login/loading case identity differs")
        require(type(login_loading.get("assertions")) is int and login_loading["assertions"]>0,"login/loading assertions absent")
        require(login_loading.get("phone_operations")==0 and login_loading.get("android_runtime") is False and login_loading.get("model_executed") is False and login_loading.get("business_verified") is False and login_loading.get("account_field_artificially_redacted") is True,"login/loading host boundary differs")
        run("ctrip-login-exit-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeCtripLoginExitHostTest",own/"fixtures",out/"CTRIP-LOGIN-EXIT-CASES.json"])
        login_exit=json.loads((out/"CTRIP-LOGIN-EXIT-CASES.json").read_text())
        require(login_exit.get("schema")=="hepta.native-ctrip-login-exit-host.v1" and login_exit.get("all_pass") is True,"typed Ctrip return cases missing")
        require(login_exit.get("case_names")==EXPECTED_CTRIP_LOGIN_EXIT_NAMES and login_exit.get("cases")==len(EXPECTED_CTRIP_LOGIN_EXIT_NAMES),"complete Ctrip return case identities differ")
        require(type(login_exit.get("assertions")) is int and login_exit["assertions"]>0,"Ctrip return assertions absent")
        require(login_exit.get("phone_operations")==0 and login_exit.get("android_runtime") is False and login_exit.get("model_executed") is False and login_exit.get("business_verified") is False and login_exit.get("account_field_artificially_redacted") is True,"Ctrip return host boundary differs")
        all_cases={"schema":"hepta.native-app-provider-composition-host.v1","all_pass":True,"cases":cases["cases"]+adapter["cases"]+resource["cases"]+shape["cases"]+modal["cases"]+calendar["cases"]+login_loading["cases"]+login_exit["cases"],"assertions":cases["assertions"]+adapter["assertions"]+resource["assertions"]+shape["checks"]+modal["assertions"]+calendar["assertions"]+login_loading["assertions"]+login_exit["assertions"],"case_names":EXPECTED_NAMES+EXPECTED_ADAPTER_NAMES+EXPECTED_RESOURCE_NAMES+EXPECTED_IMAGE_MODAL_NAMES+EXPECTED_XIAOMI_MODAL_SESSION_NAMES+EXPECTED_CTRIP_CALENDAR_NAMES+EXPECTED_CTRIP_LOGIN_LOADING_NAMES+EXPECTED_CTRIP_LOGIN_EXIT_NAMES,"provider":cases,"observation_domain":adapter,"resource_home":resource,"image_modal_shape":shape,"xiaomi_modal_session":modal,"ctrip_calendar":calendar,"ctrip_login_loading":login_loading,"ctrip_login_exit":login_exit,"phone_operations":0,"android_runtime":False,"model_executed":False,"business_verified":False}
        run("ctrip-sms-login-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeCtripSmsLoginHostTest",own/"fixtures",out/"CTRIP-SMS-LOGIN-CASES.json"])
        sms=json.loads((out/"CTRIP-SMS-LOGIN-CASES.json").read_text())
        require(sms.get("schema")=="hepta.native-ctrip-sms-login-host.v1" and sms.get("all_pass") is True,"typed SMS login cases missing")
        require(sms.get("case_names")==EXPECTED_CTRIP_SMS_LOGIN_NAMES and sms.get("cases")==len(EXPECTED_CTRIP_SMS_LOGIN_NAMES),"complete SMS login case identities differ")
        require(type(sms.get("assertions")) is int and sms["assertions"]>0,"SMS login assertions absent")
        require(sms.get("phone_operations")==0 and sms.get("android_runtime") is False and sms.get("model_executed") is False and sms.get("business_verified") is False and sms.get("source_bytes_modified") is False and sms.get("fixture_sha256")==CTRIP_SMS_LOGIN_FIXTURE["sha256"],"SMS login host boundary differs")
        all_cases["cases"]+=sms["cases"];all_cases["assertions"]+=sms["assertions"];all_cases["case_names"]+=EXPECTED_CTRIP_SMS_LOGIN_NAMES;all_cases["ctrip_sms_login"]=sms
        report["ctrip_sms_login_case_record"]={"path":str(out/"CTRIP-SMS-LOGIN-CASES.json"),"sha256":sha((out/"CTRIP-SMS-LOGIN-CASES.json").read_bytes())}
        run("ctrip-date-reservation-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeCtripDateReservationHostTest",own/"fixtures",out/"CTRIP-DATE-RESERVATION-CASES.json"])
        date=json.loads((out/"CTRIP-DATE-RESERVATION-CASES.json").read_text())
        require(date.get("schema")=="hepta.native-ctrip-date-reservation-host.v1" and date.get("all_pass") is True,"typed date reservation cases missing")
        require(date.get("case_names")==EXPECTED_CTRIP_DATE_RESERVATION_NAMES and date.get("cases")==len(EXPECTED_CTRIP_DATE_RESERVATION_NAMES),"complete date reservation case identities differ")
        require(type(date.get("assertions")) is int and date["assertions"]>0,"date reservation assertions absent")
        require(date.get("phone_operations")==0 and date.get("android_runtime") is False and date.get("model_executed") is False and date.get("business_verified") is False and date.get("actual_source_bytes_modified") is False and date.get("post_sms_return_observation_actual") is False,"date reservation host boundary differs")
        all_cases["cases"]+=date["cases"];all_cases["assertions"]+=date["assertions"];all_cases["case_names"]+=EXPECTED_CTRIP_DATE_RESERVATION_NAMES;all_cases["ctrip_date_reservation"]=date
        report["ctrip_date_reservation_case_record"]={"path":str(out/"CTRIP-DATE-RESERVATION-CASES.json"),"sha256":sha((out/"CTRIP-DATE-RESERVATION-CASES.json").read_bytes())}
        run("xiaomi-hint-width-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeXiaomiSearchHintWidthHostTest",own/"fixtures/xiaomi-search-hint-width-r18",out/"XIAOMI-HINT-WIDTH-CASES.json"])
        hint=json.loads((out/"XIAOMI-HINT-WIDTH-CASES.json").read_text())
        require(hint.get("schema")=="hepta.native-xiaomi-search-hint-width-host.v1" and hint.get("all_pass") is True,"typed actual Xiaomi hint width cases missing")
        require(hint.get("case_names")==EXPECTED_XIAOMI_HINT_WIDTH_NAMES and hint.get("cases")==len(EXPECTED_XIAOMI_HINT_WIDTH_NAMES),"complete hint width case identities differ")
        require(type(hint.get("assertions")) is int and hint["assertions"]>0,"hint width assertions absent")
        require(hint.get("phone_operations")==0 and hint.get("android_runtime") is False and hint.get("model_executed") is False and hint.get("business_verified") is False and hint.get("actual_source_bytes_modified") is False and hint.get("comparison_grants_dispatch") is False and hint.get("actual_census_pairs")==3 and hint.get("actual_live_rechecks_required") is True,"hint width host/authority boundary differs")
        all_cases["cases"]+=hint["cases"];all_cases["assertions"]+=hint["assertions"];all_cases["case_names"]+=EXPECTED_XIAOMI_HINT_WIDTH_NAMES;all_cases["xiaomi_hint_width"]=hint
        report["xiaomi_hint_width_case_record"]={"path":str(out/"XIAOMI-HINT-WIDTH-CASES.json"),"sha256":sha((out/"XIAOMI-HINT-WIDTH-CASES.json").read_bytes())}
        toolbar_root=own/"fixtures/xiaomi-frame-layout-toolbar-r8"
        toolbar_provenance=json.loads((toolbar_root/"PROVENANCE.json").read_text())
        require(toolbar_provenance.get("schema")=="hepta.native-xiaomi-frame-layout-toolbar-fixtures.v1"
                and toolbar_provenance.get("original_observation_json_unchanged") is True
                and toolbar_provenance.get("test_task_authorization_and_completion_bindings_are_explicit_host_values") is True,
                "exact archived toolbar fixture scope")
        for row in toolbar_provenance["files"]:
            raw=(toolbar_root/row["path"]).read_bytes()
            require(len(raw)==row["bytes"] and sha(raw)==row["sha256"] and row["original_bytes_preserved"] is True,"unchanged actual toolbar fixture")
        run("xiaomi-frame-layout-toolbar-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeXiaomiFrameLayoutToolbarHostTest",toolbar_root,out/"XIAOMI-FRAME-LAYOUT-TOOLBAR-CASES.json"])
        toolbar=json.loads((out/"XIAOMI-FRAME-LAYOUT-TOOLBAR-CASES.json").read_text())
        require(toolbar.get("schema")=="hepta.native-xiaomi-frame-layout-toolbar-host.v1" and toolbar.get("all_pass") is True
                and toolbar.get("case_names")==EXPECTED_XIAOMI_FRAME_LAYOUT_TOOLBAR_NAMES
                and toolbar.get("cases")==58 and toolbar.get("assertions")==87,"complete actual toolbar cases and original negative assertions")
        require(toolbar.get("phone_operations")==0 and toolbar.get("model_executed") is False
                and toolbar.get("platform_dispatch_executed") is False and toolbar.get("business_verified") is False
                and toolbar.get("source_bytes_modified") is False,"pure toolbar fixture boundary")
        all_cases["cases"]+=toolbar["cases"];all_cases["assertions"]+=toolbar["assertions"]
        all_cases["case_names"]+=EXPECTED_XIAOMI_FRAME_LAYOUT_TOOLBAR_NAMES;all_cases["xiaomi_frame_layout_toolbar"]=toolbar
        filled_root=own/"fixtures/xiaomi-filled-toolbar-42fb"
        filled_provenance=json.loads((filled_root/"PROVENANCE.json").read_text())
        require(filled_provenance.get("schema")=="hepta.native-xiaomi-filled-toolbar-fixtures.v1"
                and filled_provenance.get("original_observation_json_unchanged") is True
                and filled_provenance.get("original_typed_ax_receipts_unchanged") is True
                and filled_provenance.get("old_failed_input_preserved") is True,"exact actual filled toolbar fixture scope")
        for row in filled_provenance["files"]:
            raw=(filled_root/row["path"]).read_bytes()
            require(len(raw)==row["bytes"] and sha(raw)==row["sha256"] and row["original_bytes_preserved"] is True,"unchanged actual filled toolbar/AX fixture")
        run("xiaomi-filled-toolbar-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeXiaomiFilledToolbarHostTest",filled_root,out/"XIAOMI-FILLED-TOOLBAR-CASES.json"])
        filled=json.loads((out/"XIAOMI-FILLED-TOOLBAR-CASES.json").read_text())
        require(filled.get("schema")=="hepta.native-xiaomi-filled-toolbar-host.v1" and filled.get("all_pass") is True
                and filled.get("case_names")==EXPECTED_XIAOMI_FILLED_TOOLBAR_NAMES
                and filled.get("cases")==36 and filled.get("assertions")==201,"complete actual filled toolbar cases")
        require(filled.get("phone_operations")==0 and filled.get("android_runtime") is False
                and filled.get("model_executed") is False and filled.get("platform_dispatch_executed") is False
                and filled.get("business_verified") is False and filled.get("query_execution_verified") is False
                and filled.get("actual_typed_AX_receipts_revalidated") is True
                and filled.get("original_fixture_bytes_unchanged") is True,"actual parser-only filled toolbar boundary")
        all_cases["cases"]+=filled["cases"];all_cases["assertions"]+=filled["assertions"]
        all_cases["case_names"]+=EXPECTED_XIAOMI_FILLED_TOOLBAR_NAMES;all_cases["xiaomi_filled_toolbar"]=filled
        report["xiaomi_filled_toolbar_case_record"]={"path":str(out/"XIAOMI-FILLED-TOOLBAR-CASES.json"),"sha256":sha((out/"XIAOMI-FILLED-TOOLBAR-CASES.json").read_bytes())}
        query_root=own/"fixtures/xiaomi-query-stale-e7ef24"
        query_provenance=json.loads((query_root/"PROVENANCE.json").read_text())
        require(query_provenance.get("schema")=="hepta.native-xiaomi-query-stale-fixtures.v1"
                and query_provenance.get("source_head")=="86d73a3531c64846fa8e60bf9f3f6147ca0e988b"
                and query_provenance.get("task_id")=="e7ef24e6fe004f4494a9363f5b27006b"
                and query_provenance.get("private_originals_preserved") is True
                and query_provenance.get("unchanged_fixture_files")==6 and query_provenance.get("derived_fixture_files")==1
                and query_provenance.get("full_action_record_published") is False
                and query_provenance.get("live_dispatch_authority") is False,"exact actual Xiaomi no-effect fixture scope")
        for row in query_provenance["files"]:
            raw=(query_root/row["path"]).read_bytes()
            require(len(raw)==row["bytes"] and sha(raw)==row["sha256"],"unchanged actual Xiaomi stale query/AX fixture")
        run("xiaomi-query-reservation-cases",[jdk/"bin/java","-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.NativeXiaomiQueryReservationHostTest",query_root,out/"XIAOMI-QUERY-RESERVATION-CASES.json"])
        query_release=json.loads((out/"XIAOMI-QUERY-RESERVATION-CASES.json").read_text())
        require(query_release.get("schema")=="hepta.native-xiaomi-query-reservation-host.v1"
                and query_release.get("all_pass") is True and query_release.get("case_names")==EXPECTED_XIAOMI_QUERY_RESERVATION_NAMES
                and query_release.get("cases")==31 and query_release.get("assertions")==415,"complete actual Xiaomi query reservation cases")
        require(query_release.get("phone_operations")==0 and query_release.get("android_dispatch") is False
                and query_release.get("business_verified") is False and query_release.get("actual_fixture_sha256_bound") is True
                and query_release.get("original_failed_receipt_unchanged") is True
                and query_release.get("host_selection_authorization_binding_synthetic") is True
                and query_release.get("original_node_and_execution_facts_preserved") is True,"actual no-effect receipt and explicit host Session boundary")
        all_cases["cases"]+=query_release["cases"];all_cases["assertions"]+=query_release["assertions"]
        all_cases["case_names"]+=EXPECTED_XIAOMI_QUERY_RESERVATION_NAMES;all_cases["xiaomi_query_reservation"]=query_release
        report["xiaomi_query_reservation_case_record"]={"path":str(out/"XIAOMI-QUERY-RESERVATION-CASES.json"),"sha256":sha((out/"XIAOMI-QUERY-RESERVATION-CASES.json").read_bytes())}
        write(out/"CASES.json",(json.dumps(all_cases,ensure_ascii=False,indent=2)+"\n").encode())
        report["cases"]=all_cases;report["case_records"]={p.name:{"path":str(p),"sha256":sha(p.read_bytes()),"bytes":p.stat().st_size} for p in (out/"CASES.json",out/"PROVIDER-CASES.json",out/"OBSERVATION-CASES.json",out/"RESOURCE-HOME-CASES.json",out/"IMAGE-MODAL-CASES.json",out/"XIAOMI-MODAL-SESSION-CASES.json",out/"CALENDAR-CASES.json",out/"CTRIP-LOGIN-LOADING-CASES.json",out/"CTRIP-LOGIN-EXIT-CASES.json")};report["all_pass"]=True
    except Exception as error:report["failure"]={"type":type(error).__name__,"message":str(error)}
    finally:
        after=inventory(source);report["inputs_unchanged"]=before==after;report["tools_after"]={p:sha(Path(p).read_bytes()) for p in tools}
        report["tools_unchanged"]=tools==report["tools_after"];report["all_pass"]=report["all_pass"] and report["inputs_unchanged"] and report["tools_unchanged"]
        if before!=after:report["changed_inputs"]=[p for p in sorted(set(before)|set(after)) if before.get(p)!=after.get(p)]
        raw=(json.dumps(report,ensure_ascii=False,indent=2)+"\n").encode();write(out/"RESULT.json",raw)
        print(json.dumps({"all_pass":report["all_pass"],"cases":report.get("cases",{}).get("cases"),"assertions":report.get("cases",{}).get("assertions"),"failure":report.get("failure"),"result":str(out/"RESULT.json"),"sha256":sha(raw)}))
    return 0 if report["all_pass"] else 1
if __name__=="__main__":raise SystemExit(main())

